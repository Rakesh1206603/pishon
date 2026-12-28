import { DOCUMENT } from '@angular/common';
import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { HeaderComponent } from './shared/header';
import { FooterComponent } from './shared/footer';
import { I18nService } from './core/i18n.service';
import { SettingsService } from './core/settings.service';
import { VisitService } from './core/visit.service';

/** Browser-tab titles that follow the chosen language. Product pages set their own. */
const TITLES: Record<string, string> = {
  '/cart': 'cart.title', '/checkout': 'title.checkout', '/track': 'track.title',
  '/about': 'page.about', '/contact': 'page.contact', '/terms': 'page.terms',
  '/privacy': 'page.privacy', '/shipping': 'page.shipping', '/returns': 'page.returns',
  '/order/processing': 'proc.title', '/order/confirmed': 'title.done',
};

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, HeaderComponent, FooterComponent],
  template: `
    @if (showShopChrome()) { <app-header /> }
    <main [class.main--bare]="!showShopChrome()"><router-outlet /></main>
    @if (showShopChrome()) { <app-footer /> }
  `,
  styles: [`:host { display: flex; flex-direction: column; min-height: 100vh; }
            main { flex: 1; }
            .main--bare { display: flex; flex-direction: column; }`],
})
export class App implements OnInit {
  private readonly settings = inject(SettingsService);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);
  private readonly visits = inject(VisitService);
  private readonly title = inject(Title);
  private readonly document = inject(DOCUMENT);

  private readonly url = signal('');

  /** Admin screens carry their own chrome, so the shop header and footer are hidden there. */
  readonly showShopChrome = signal(!this.router.url.startsWith('/admin'));

  constructor() {
    // The "shop" class on <html> switches the customer theme on; admin keeps its own.
    effect(() => this.document.documentElement.classList.toggle('shop', this.showShopChrome()));

    effect(() => {
      const path = this.url().split(/[?#]/)[0];
      if (!path || path.startsWith('/admin') || path.startsWith('/product')) {
        return;
      }
      const key = TITLES[path.startsWith('/order/confirmed') ? '/order/confirmed'
        : path.startsWith('/track') ? '/track' : path];
      this.title.setTitle(key ? `${this.i18n.t(key)} | Pishon` : this.i18n.t('title.home'));
    });
  }

  ngOnInit(): void {
    this.settings.load();

    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe(e => {
        this.showShopChrome.set(!e.urlAfterRedirects.startsWith('/admin'));
        this.url.set(e.urlAfterRedirects);
        this.visits.page(e.urlAfterRedirects);
      });
  }
}
