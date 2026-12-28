import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { I18nService } from '../core/i18n.service';
import { SettingsService } from '../core/settings.service';
import { setting, whatsappLink } from '../core/settings-value';

export const HELP_PAGES = ['contact', 'shipping', 'returns', 'about', 'privacy', 'terms'];

@Component({
  selector: 'app-footer',
  imports: [RouterLink],
  template: `
    @if (s.settings(); as st) {
      <footer class="green">
        <div class="box ft">
          <div class="ft__cols">
            <div class="ft__brand">
              <a routerLink="/" class="mark serif">{{ wordmark() }}</a>
              <p>{{ i18n.t('footer.tagline') }}</p>
            </div>

            @if (value(st.supportPhone) || value(st.whatsappNumber) || value(st.businessEmail)) {
            <div class="ft__contact">
              <strong>{{ i18n.t('footer.contact') }}</strong>
              @if (value(st.supportPhone); as phone) { <a [href]="'tel:' + phone">{{ phone }}</a> }
              @if (value(st.whatsappNumber); as wa) {
                <a [href]="whatsapp(wa)" target="_blank" rel="noopener">WhatsApp</a>
              }
              @if (value(st.businessEmail); as email) { <a [href]="'mailto:' + email">{{ email }}</a> }
            </div>

            }

            <div class="ft__help">
              <strong>{{ i18n.t('footer.help') }}</strong>
              <div>
                @for (p of pages; track p) { <a [routerLink]="'/' + p">{{ i18n.t('page.' + p) }}</a> }
              </div>
            </div>

            <div class="ft__reg">
              <strong>{{ i18n.t('footer.registered') }}</strong>
              <!-- Both numbers must be visible for payment gateway review. -->
              <p>
                @if (value(st.ayushLicenceNo); as v) { <span>{{ i18n.t('reg.ayush') }} {{ v }}</span> }
                @if (value(st.udyamNumber); as v) { <span>{{ i18n.t('reg.udyam') }} {{ v }}</span> }
                @if (value(st.gstin); as v) { <span>{{ i18n.t('reg.gstin') }} {{ v }}</span> }
              </p>
              <p>{{ st.businessAddress }}</p>
            </div>
          </div>

          @if (auth.isLoggedIn() && !st.readyToGoLive) {
            <p class="setup">{{ i18n.t('admin.setup', { list: st.missingSettings.join(', ') }) }}</p>
          }

          <div class="ft__legal">
            <span>&copy; {{ year }} {{ st.brandName }}</span>
            <span>{{ i18n.t('footer.externalUse') }}</span>
          </div>
        </div>
      </footer>
    }
  `,
  styles: [`
    .ft { display: flex; flex-direction: column; gap: 52px; padding-block: 72px 32px; }
    .ft__cols { display: flex; flex-wrap: wrap; gap: 36px 64px; }
    .ft__brand { flex: 2 1 300px; }
    .mark { font-size: 64px; line-height: 1; letter-spacing: -.02em; text-decoration: none; }
    .ft__brand p { margin-top: 14px; max-width: 340px; }
    strong { color: var(--pale-gold); }
    .ft__contact { flex: 1 1 150px; display: flex; flex-direction: column; align-items: flex-start; }
    .ft__contact a { min-height: 44px; display: flex; align-items: center; overflow-wrap: anywhere; }
    .ft__help { flex: 1 1 180px; }
    .ft__help div { display: grid; justify-items: start; column-gap: 16px; }
    .ft__help a { min-height: 44px; display: flex; align-items: center; text-decoration: none; }
    .ft__help a:hover { text-decoration: underline; }
    .ft__reg { flex: 1 1 270px; }
    .ft__reg p { margin-top: 10px; }
    .ft__reg span { display: block; }
    .setup { border: 2px dashed var(--pale-gold); border-radius: 4px; padding: 12px 16px; }
    .ft__legal { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 8px 32px;
                 border-top: 1px solid #4FA277; padding-top: 20px; font-size: 17px; }
    @media (max-width: 859px) {
      .ft__help { flex-basis: 100%; }
      .ft__help div { grid-template-columns: repeat(2, minmax(0, 1fr)); }
    }
  `],
})
export class FooterComponent {
  readonly s = inject(SettingsService);
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthService);
  readonly year = new Date().getFullYear();
  readonly pages = HELP_PAGES;
  readonly value = setting;
  readonly whatsapp = whatsappLink;

  readonly wordmark = computed(() =>
    (this.s.settings()?.brandName ?? 'Pishon').trim().split(/\s+/)[0].toLowerCase());
}
