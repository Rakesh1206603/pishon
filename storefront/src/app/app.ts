import { Component, OnInit, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { HeaderComponent } from './shared/header';
import { FooterComponent } from './shared/footer';
import { SettingsService } from './core/settings.service';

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

  /** Admin screens carry their own chrome, so the shop header and footer are hidden there. */
  readonly showShopChrome = signal(!this.router.url.startsWith('/admin'));

  ngOnInit(): void {
    this.settings.load();

    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe(e => this.showShopChrome.set(!e.urlAfterRedirects.startsWith('/admin')));
  }
}
