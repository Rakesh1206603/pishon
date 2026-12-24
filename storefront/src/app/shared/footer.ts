import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '../core/i18n.service';
import { SettingsService } from '../core/settings.service';

const PLACEHOLDER = 'NOT_SET';

@Component({
  selector: 'app-footer',
  imports: [RouterLink],
  template: `
    @if (s.settings(); as st) {
      <footer class="ft">
        <div class="wrap ft__top">
          <a routerLink="/" class="ft__mark">{{ wordmark() }}</a>
          <span class="ft__tag">{{ i18n.t('footer.tagline') }}</span>
        </div>

        <div class="wrap ft__grid small">
          <div>
            <h4>{{ i18n.t('footer.contact') }}</h4>
            @if (has(st.supportPhone)) {
              <a href="tel:{{ st.supportPhone }}">{{ st.supportPhone }}</a>
            } @else { <span class="dim">{{ i18n.t('footer.phoneNotSet') }}</span> }
            @if (has(st.businessEmail)) {
              <a href="mailto:{{ st.businessEmail }}">{{ st.businessEmail }}</a>
            }
            @if (has(st.whatsappNumber)) {
              <a class="wa" [href]="'https://wa.me/91' + st.whatsappNumber"
                 target="_blank" rel="noopener">WhatsApp</a>
            }
          </div>

          <div>
            <h4>{{ i18n.t('footer.shop') }}</h4>
            <a routerLink="/cart">{{ i18n.t('footer.yourCart') }}</a>
            <a routerLink="/track">{{ i18n.t('footer.trackOrder') }}</a>
            <a routerLink="/" fragment="faq">{{ i18n.t('nav.faq') }}</a>
            <a routerLink="/about">About us</a>
          </div>

          <div>
            <h4>Policies</h4>
            <a routerLink="/contact">Contact us</a>
            <a routerLink="/shipping">Shipping policy</a>
            <a routerLink="/returns">Returns &amp; refunds</a>
            <a routerLink="/privacy">Privacy policy</a>
            <a routerLink="/terms">Terms &amp; conditions</a>
          </div>

          <div>
            <h4>{{ i18n.t('footer.registered') }}</h4>
            <!-- Both numbers must be visible for payment gateway review. -->
            @if (has(st.ayushLicenceNo)) {
              <span>AYUSH Licence {{ st.ayushLicenceNo }}</span>
            } @else { <span class="warn">{{ i18n.t('footer.licenceNotSet') }}</span> }
            <span>Udyam {{ st.udyamNumber }}</span>
            <span class="dim">{{ st.businessAddress }}</span>
          </div>
        </div>

        @if (!st.readyToGoLive) {
          <div class="wrap">
            <!-- Visible only while setup is incomplete. -->
            <div class="setup small">
              <strong>Setup incomplete.</strong>
              Fill these in before going live: {{ st.missingSettings.join(', ') }}.
            </div>
          </div>
        }

        <div class="wrap ft__legal small">
          <span>&copy; {{ year }} {{ st.brandName }}</span>
          <span>{{ i18n.t('footer.externalUse') }}</span>
        </div>
      </footer>
    }
  `,
  styles: [`
    .ft { background: var(--green-900); color: var(--cream-100); padding: 3rem 0 1.4rem; }
    .ft__top { display: flex; align-items: baseline; justify-content: space-between;
               gap: 1.5rem; flex-wrap: wrap; padding-bottom: 1.6rem;
               border-bottom: 1px solid rgba(241,245,235,.16); }
    .ft__mark { font-family: var(--font-head); font-weight: 800; font-size: 2rem;
                color: var(--cream-50); letter-spacing: -.035em; text-decoration: none; }
    .ft__tag { color: rgba(241,245,235,.72); font-size: .9rem; }

    .ft__grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
                gap: 1.8rem; padding: 1.8rem 0; }
    .ft h4 { color: var(--amber-500); font-size: .72rem; letter-spacing: .14em;
             text-transform: uppercase; margin-bottom: .8rem; }
    .ft a, .ft span { display: block; color: rgba(241,245,235,.85); margin-bottom: .4rem; }
    .ft a:hover { color: var(--amber-400); }
    .wa { color: var(--amber-500) !important; font-weight: 600; }
    .dim { color: rgba(241,245,235,.5) !important; }
    .warn { color: var(--amber-400) !important; }

    .setup { background: rgba(233,168,37,.14); border-left: 3px solid var(--amber-500);
             padding: .8rem 1rem; border-radius: 0 6px 6px 0; margin-bottom: 1.4rem;
             color: var(--gold-300); }
    .setup strong { color: var(--amber-400); }

    .ft__legal { display: flex; justify-content: space-between; gap: 1rem; flex-wrap: wrap;
                 border-top: 1px solid rgba(241,245,235,.16); padding-top: 1.2rem; }
    .ft__legal span { color: rgba(241,245,235,.55); margin: 0; }
  `],
})
export class FooterComponent {
  readonly s = inject(SettingsService);
  readonly i18n = inject(I18nService);
  readonly year = new Date().getFullYear();

  readonly wordmark = computed(() =>
    (this.s.settings()?.brandName ?? 'Pishon').trim().split(/\s+/)[0].toLowerCase());

  has(value: string | null | undefined): boolean {
    return !!value && value !== PLACEHOLDER;
  }
}
