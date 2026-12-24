import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { I18nService } from '../../core/i18n.service';
import { SettingsService } from '../../core/settings.service';

type PolicyKind = 'about' | 'terms' | 'privacy' | 'shipping' | 'returns' | 'contact';

const PLACEHOLDER = 'NOT_SET';

/**
 * One component serving every static page. The text lives in business settings
 * so the owner edits it in admin, and payment-gateway reviewers find real pages
 * at real URLs rather than policies buried in a dashboard.
 */
@Component({
  selector: 'app-policy',
  imports: [RouterLink],
  templateUrl: './policy.html',
  styleUrl: './policy.css',
})
export class PolicyPage {
  private readonly route = inject(ActivatedRoute);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);

  private readonly kind = toSignal(
    this.route.data.pipe(map(d => d['kind'] as PolicyKind)),
    { initialValue: 'about' as PolicyKind });

  readonly title = computed(() => {
    switch (this.kind()) {
      case 'terms': return 'Terms & Conditions';
      case 'privacy': return 'Privacy Policy';
      case 'shipping': return 'Shipping Policy';
      case 'returns': return 'Return & Refund Policy';
      case 'contact': return 'Contact Us';
      default: return 'About Us';
    }
  });

  readonly isContact = computed(() => this.kind() === 'contact');

  readonly body = computed(() => {
    const s = this.settings.settings();
    if (!s) {
      return '';
    }
    const raw = (() => {
      switch (this.kind()) {
        case 'terms': return s.termsAndConditions;
        case 'privacy': return s.privacyPolicy;
        case 'shipping': return s.shippingPolicy;
        case 'returns': return s.returnPolicy;
        case 'about': return s.aboutUs;
        default: return '';
      }
    })();
    return raw && raw !== PLACEHOLDER ? raw : '';
  });

  /** Split on blank lines so the owner's plain text renders as paragraphs. */
  readonly paragraphs = computed<string[]>(() =>
    this.body().split(/\n\s*\n/).map((p: string) => p.trim()).filter(Boolean));

  has(value: string | null | undefined): boolean {
    return !!value && value !== PLACEHOLDER && !!value.trim();
  }
}
