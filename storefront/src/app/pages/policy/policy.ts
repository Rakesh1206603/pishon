import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { SettingsService } from '../../core/settings.service';
import { setting, whatsappLink } from '../../core/settings-value';
import { HELP_PAGES } from '../../shared/footer';

type PolicyKind = 'about' | 'terms' | 'privacy' | 'shipping' | 'returns' | 'contact';

/**
 * One component serving every static page. The text lives in business settings
 * so the owner edits it in admin, and payment-gateway reviewers find real pages
 * at real URLs rather than policies buried in a dashboard.
 */
@Component({
  selector: 'app-policy',
  imports: [RouterLink, MoneyPipe],
  templateUrl: './policy.html',
  styleUrl: './policy.css',
})
export class PolicyPage {
  private readonly route = inject(ActivatedRoute);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthService);
  readonly pages = HELP_PAGES;
  readonly value = setting;
  readonly whatsapp = whatsappLink;

  readonly kind = toSignal(
    this.route.data.pipe(map(d => d['kind'] as PolicyKind)),
    { initialValue: 'about' as PolicyKind });

  readonly body = computed(() => {
    const s = this.settings.settings();
    switch (this.kind()) {
      case 'terms': return setting(s?.termsAndConditions);
      case 'privacy': return setting(s?.privacyPolicy);
      case 'shipping': return setting(s?.shippingPolicy);
      case 'returns': return setting(s?.returnPolicy);
      case 'about': return setting(s?.aboutUs);
      default: return '';
    }
  });

  /** Split on blank lines so the owner's plain text renders as paragraphs. */
  readonly paragraphs = computed<string[]>(() =>
    this.body().split(/\n\s*\n/).map((p: string) => p.trim()).filter(Boolean));
}
