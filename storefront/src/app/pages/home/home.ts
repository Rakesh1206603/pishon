import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { bySize, herbs, moreHerbs } from '../../core/catalog';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { Product, Variant } from '../../core/models';
import { SettingsService } from '../../core/settings.service';
import { setting } from '../../core/settings-value';
import { TrackPanelComponent } from '../../shared/track-panel';

@Component({
  selector: 'app-home',
  imports: [RouterLink, MoneyPipe, TrackPanelComponent],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class HomePage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  private readonly money = new MoneyPipe();
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);

  readonly product = signal<Product | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly qty = signal(1);
  readonly added = signal(false);
  readonly openFaq = signal<number | null>(0);
  private readonly chosenId = signal<number | null>(null);

  readonly sizes = computed(() => bySize(this.product()));
  readonly variant = computed(() =>
    this.sizes().find(v => v.id === this.chosenId()) ?? this.sizes()[0] ?? null);

  readonly shipsFree = computed(() => {
    const threshold = this.settings.settings()?.freeShippingAbovePaise;
    const v = this.variant();
    return threshold != null && !!v && v.salePricePaise * this.qty() >= threshold;
  });

  private readonly herbList = computed(() => herbs(this.product()?.ingredients, this.i18n.lang()));
  readonly oils = computed(() => this.herbList().filter(h => h.isOil));
  readonly infusions = computed(() => this.herbList().filter(h => !h.isOil));
  readonly more = computed(() => moreHerbs(this.herbList()));

  readonly steps = [1, 2, 3];

  /** Delivery figures and return policy come from settings; nothing is invented. */
  readonly faqs = computed(() => {
    const s = this.settings.settings();
    const t = (k: string, v?: Record<string, string>) => this.i18n.t(k, v);
    // The owner's own policy text wins; it is not translated automatically.
    const policy = setting(s?.returnPolicy);
    return [
      { q: t('faq.q1'), a: t('faq.a1') },
      { q: t('faq.q0'), a: t('faq.a0') },
      ...(s ? [{
        q: t('faq.q2'),
        a: t('faq.a2', {
          flat: this.money.transform(s.flatShippingPaise),
          free: this.money.transform(s.freeShippingAbovePaise),
        }),
      }] : []),
      { q: t('faq.q3'), a: t('faq.a3') },
      { q: t('faq.q4'), a: policy || t('faq.a4') },
    ];
  });

  ngOnInit(): void {
    this.api.products().subscribe({
      next: list => {
        this.product.set(list[0] ?? null);
        this.cart.reconcileStock(list);
        this.loading.set(false);
      },
      error: () => { this.failed.set(true); this.loading.set(false); },
    });
  }

  select(v: Variant): void {
    this.chosenId.set(v.id);
    this.qty.set(Math.max(1, Math.min(this.qty(), v.sellableQty)));
    this.added.set(false);
  }

  changeQty(delta: number): void {
    const max = this.variant()?.sellableQty ?? 1;
    this.qty.update(q => Math.max(1, Math.min(q + delta, max)));
  }

  addToCart(): void {
    const p = this.product();
    const v = this.variant();
    if (!p || !v || v.sellableQty <= 0) {
      return;
    }
    this.cart.add(p, v, this.qty());
    this.added.set(true);
    setTimeout(() => this.added.set(false), 2400);
  }

  buyNow(): void {
    this.addToCart();
    this.router.navigate(['/checkout']);
  }

  track(code: string): void {
    this.router.navigate(['/track', code]);
  }
}
