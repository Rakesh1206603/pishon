import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { CartService } from '../core/cart.service';
import { I18nService } from '../core/i18n.service';
import { SettingsService } from '../core/settings.service';

@Component({
  selector: 'app-header',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <div class="strip small">
      <div class="wrap strip__in">
        <span>{{ i18n.t('strip.freeDelivery') }}</span>
        <span class="strip__right">
          <span class="strip__origin">{{ i18n.t('strip.origin') }}</span>
          <button class="lang" (click)="i18n.toggle()"
                  [attr.aria-label]="i18n.isTamil() ? 'Switch to English' : 'தமிழுக்கு மாற்று'">
            {{ i18n.t('lang.switch') }}
          </button>
        </span>
      </div>
    </div>

    <header class="hdr">
      <div class="wrap hdr__inner">
        <a routerLink="/" class="brand" [attr.aria-label]="brandName() + ' home'">
          <img [src]="logoPath()" alt="" class="brand__logo" (error)="onLogoMissing()" />
          <span class="brand__text">
            <!-- Wordmark only. The descriptor below is not repeated, which the
                 earlier lockup did because brandName already contains it. -->
            <strong>{{ wordmark() }}</strong>
            <em>{{ descriptor() }}</em>
          </span>
        </a>

        <button class="burger" (click)="open.set(!open())"
                [attr.aria-expanded]="open()" aria-label="Toggle menu">
          <span></span><span></span><span></span>
        </button>

        <nav class="nav" [class.nav--open]="open()" (click)="open.set(false)">
          <a routerLink="/" fragment="ingredients">{{ i18n.t('nav.ingredients') }}</a>
          <a routerLink="/" fragment="how-to-use">{{ i18n.t('nav.howToUse') }}</a>
          <a routerLink="/" fragment="faq">{{ i18n.t('nav.faq') }}</a>
          <a routerLink="/track" routerLinkActive="is-active">{{ i18n.t('nav.track') }}</a>
          <a routerLink="/cart" class="cartlink" routerLinkActive="is-active">
            {{ i18n.t('nav.cart', { count: cart.count() }) }}
          </a>
        </nav>
      </div>
    </header>
  `,
  styles: [`
    .strip { background: var(--green-900); color: var(--cream-100); font-size: .76rem;
             font-weight: 500; }
    .strip__in { display: flex; justify-content: space-between; gap: 1rem;
                 padding-top: .55rem; padding-bottom: .55rem; }
    .strip__right { display: inline-flex; align-items: center; gap: .9rem; }
    .strip__origin { color: rgba(241,245,235,.8); }
    .lang { background: transparent; border: 1px solid rgba(241,245,235,.42);
            color: var(--cream-100); border-radius: 5px; padding: .08rem .55rem;
            font: inherit; font-size: .72rem; font-weight: 600; cursor: pointer;
            transition: background .16s ease, color .16s ease; }
    .lang:hover { background: var(--cream-100); color: var(--green-900); }

    .hdr {
      position: sticky; top: 0; z-index: 50;
      background: rgba(246,249,241,.95);
      backdrop-filter: blur(10px);
      border-bottom: 1px solid var(--cream-200);
    }
    .hdr__inner { display: flex; align-items: center; justify-content: space-between;
                  gap: 1rem; min-height: 66px; }

    .brand { display: flex; align-items: center; gap: .55rem; text-decoration: none; }
    .brand__logo { width: 32px; height: 32px; object-fit: contain; }
    .brand__text { display: flex; flex-direction: column; line-height: 1; }
    .brand__text strong {
      font-family: var(--font-head); font-weight: 800; font-size: 1.5rem;
      color: var(--green-900); letter-spacing: -.035em;
    }
    /* The descriptor lives in the footer; repeating it beside the wordmark
       duplicated the brand name on every page. */
    .brand__text em { display: none; }

    .nav { display: flex; align-items: center; gap: 1.6rem; }
    .nav a { color: var(--green-900); font-size: .9rem; font-weight: 500; position: relative; }
    .nav a:not(.cartlink)::after {
      content: ''; position: absolute; left: 0; right: 100%; bottom: -4px; height: 2px;
      background: var(--amber-500); transition: right .24s cubic-bezier(.22,.8,.3,1);
    }
    .nav a:not(.cartlink):hover::after,
    .nav a:not(.cartlink).is-active::after { right: 0; }
    .nav a:hover { text-decoration: none; }

    /* Bordered box, matching the template rather than a filled pill. */
    .cartlink { border: 1.5px solid var(--green-900); color: var(--green-900) !important;
                padding: .45rem 1rem; border-radius: 8px; font-weight: 600;
                transition: background .18s ease, color .18s ease; }
    .cartlink:hover { background: var(--green-900); color: var(--cream-50) !important; }

    .burger { display: none; background: none; border: 0; cursor: pointer; padding: .4rem; }
    .burger span { display: block; width: 23px; height: 2px; background: var(--green-900); margin: 4.5px 0; }

    @media (max-width: 880px) {
      .strip__ship { display: none; }
      .burger { display: block; }
      .nav { position: absolute; top: 74px; left: 0; right: 0;
             flex-direction: column; align-items: flex-start; gap: 0;
             background: var(--cream-50); border-bottom: 1px solid var(--cream-200);
             max-height: 0; overflow: hidden; transition: max-height .28s ease; }
      .nav--open { max-height: 400px; }
      .nav a { padding: .9rem 22px; width: 100%; }
      .cartlink { margin: .6rem 22px 1.1rem; }
    }
  `],
})
export class HeaderComponent {
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);
  readonly open = signal(false);
  private readonly logoBroken = signal(false);

  readonly brandName = computed(() => this.settings.settings()?.brandName ?? 'Pishon');

  /** Just the name, lowercase, as it appears in the brand mark. */
  readonly wordmark = computed(() => this.brandName().trim().split(/\s+/)[0].toLowerCase());

  /** Whatever follows the name, so the descriptor is never printed twice. */
  readonly descriptor = computed(() => {
    const rest = this.brandName().trim().split(/\s+/).slice(1).join(' ');
    return rest || 'Ayurvedic Herbal Products';
  });

  logoPath(): string {
    if (this.logoBroken()) {
      return '/brand/logo-placeholder.svg';
    }
    return this.settings.settings()?.logoPath || '/brand/logo-placeholder.svg';
  }

  onLogoMissing(): void {
    this.logoBroken.set(true);
  }
}
