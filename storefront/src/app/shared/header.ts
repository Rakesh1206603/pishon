import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { CartService } from '../core/cart.service';
import { I18nService } from '../core/i18n.service';
import { SettingsService } from '../core/settings.service';

@Component({
  selector: 'app-header',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="green">
      <div class="box bar">
        <a routerLink="/" class="mark serif" [attr.aria-label]="i18n.t('head.home')"
           (click)="open.set(false)">{{ wordmark() }}</a>

        <nav class="nav" id="shop-nav" [class.is-open]="open()" [attr.aria-label]="i18n.t('head.main')"
             (click)="open.set(false)">
          <a routerLink="/" fragment="ingredients">{{ i18n.t('nav.ingredients') }}</a>
          <a routerLink="/" fragment="how-to-use">{{ i18n.t('nav.howToUse') }}</a>
          <a routerLink="/" fragment="faq">{{ i18n.t('nav.faq') }}</a>
          <a routerLink="/track" routerLinkActive="is-active">{{ i18n.t('nav.track') }}</a>
        </nav>

        <div class="acts">
          <button type="button" class="lang" (click)="i18n.toggle()"
                  [attr.aria-label]="i18n.t('head.switch')">{{ i18n.t('lang.switch') }}</button>
          <a routerLink="/cart" class="cart">{{ i18n.t('nav.cart', { count: cart.count() }) }}</a>
          <button type="button" class="burger" (click)="open.set(!open())" aria-controls="shop-nav"
                  [attr.aria-expanded]="open()" [attr.aria-label]="i18n.t('head.menu')">
            <svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true">
              <path d="M3 7H23M3 13H23M3 19H23" stroke="#ffffff" stroke-width="2.4" stroke-linecap="round" />
            </svg>
          </button>
        </div>
      </div>
    </header>
  `,
  styles: [`
    header { position: relative; z-index: 3; }
    .bar { display: flex; align-items: center; gap: 32px; padding-block: 16px; }
    .mark { min-height: 44px; display: flex; align-items: center; font-size: 36px; line-height: 1;
            letter-spacing: -.02em; text-decoration: none; }
    .nav { display: flex; gap: 8px; margin-left: auto; }
    .nav a { display: flex; align-items: center; min-height: 44px; padding: 0 12px;
             font-size: 18px; font-weight: 500; text-decoration: none; }
    .nav a.is-active { text-decoration: underline 2px var(--gold); text-underline-offset: 8px; }
    .acts { display: flex; align-items: center; gap: 10px; }
    .lang, .burger { border: 0; background: none; color: var(--white); cursor: pointer; font: inherit; }
    .lang { min-height: 44px; padding: 0 10px; font-size: 17px; font-weight: 600; }
    .acts .cart { display: flex; align-items: center; min-height: 44px; padding: 0 16px; border-radius: 4px;
            background: var(--white); color: var(--ink); font-size: 17px; font-weight: 700;
            white-space: nowrap; text-decoration: none; }
    .burger { display: none; width: 44px; height: 44px; padding: 0; }

    /* Tamil menu words are longer: on narrower desktop screens they take a second row. */
    @media (min-width: 860px) and (max-width: 1099px) {
      :host-context(html[lang='ta']) .bar { flex-wrap: wrap; row-gap: 4px; }
      :host-context(html[lang='ta']) .nav { order: 3; width: 100%; margin-left: -12px; }
      :host-context(html[lang='ta']) .acts { margin-left: auto; }
    }

    @media (max-width: 859px) {
      .bar { flex-wrap: wrap; gap: 0 12px; }
      .acts { margin-left: auto; gap: 6px; }
      .lang { padding: 0 6px; }
      .acts .cart { padding: 0 12px; }
      .burger { display: block; }
      .nav { display: none; order: 3; flex-direction: column; gap: 0; width: 100%; margin: 16px 0 -16px;
             padding-bottom: 16px; }
      .nav.is-open { display: flex; }
      .nav a { min-height: 54px; padding: 0; font-size: 20px; font-weight: 600; border-top: 1px solid #4FA277; }
      .nav a.is-active { text-underline-offset: 8px; }
    }
  `],
})
export class HeaderComponent {
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);
  readonly open = signal(false);

  /** Just the name, lowercase, as it appears in the brand mark. */
  readonly wordmark = computed(() =>
    (this.settings.settings()?.brandName ?? 'Pishon').trim().split(/\s+/)[0].toLowerCase());
}
