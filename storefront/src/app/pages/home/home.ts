import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import {
  FALLBACK_FREE_SHIPPING_ABOVE_PAISE, FALLBACK_PRODUCT, FALLBACK_WHATSAPP_NUMBER,
  bySize, defaultVariant, herbs, moreHerbs,
} from '../../core/catalog';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { Product, Variant } from '../../core/models';
import { SettingsService } from '../../core/settings.service';
import { setting, whatsappLink } from '../../core/settings-value';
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

  /**
   * Starts as the instant-render fallback so size, price and the buy buttons
   * are on screen immediately; replaced by live API data when it arrives.
   * Nothing can be added to the cart until `confirmed` is true.
   */
  readonly product = signal<Product | null>(FALLBACK_PRODUCT);
  readonly confirmed = signal(false);
  readonly failed = signal(false);
  readonly qty = signal(1);
  readonly added = signal(false);
  readonly openFaq = signal<number | null>(0);
  private readonly chosenSizeMl = signal(500);
  /** A buy/add click made while waiting for the API, run once it confirms. */
  private readonly pending = signal<'add' | 'buy' | null>(null);

  readonly sizes = computed(() => bySize(this.product()));
  readonly variant = computed(() =>
    this.sizes().find(v => v.packSizeMl === this.chosenSizeMl())
      ?? defaultVariant(this.product()));

  readonly shipsFree = computed(() => {
    const threshold = this.settings.settings()?.freeShippingAbovePaise
      ?? FALLBACK_FREE_SHIPPING_ABOVE_PAISE;
    const v = this.variant();
    return !!v && v.salePricePaise * this.qty() >= threshold;
  });

  readonly whatsapp = computed(() =>
    whatsappLink(setting(this.settings.settings()?.whatsappNumber)
      || FALLBACK_WHATSAPP_NUMBER));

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
    this.load();
  }

  /** Fetches live price/stock in the background; also the retry action. */
  load(): void {
    this.failed.set(false);
    this.api.products().subscribe({
      next: list => {
        const live = list[0] ?? null;
        if (live) {
          this.product.set(live);
          this.cart.reconcileStock(list);
          this.confirmed.set(true);
          const v = this.variant();
          if (v) {
            this.qty.set(Math.max(1, Math.min(this.qty(), Math.max(v.sellableQty, 1))));
          }
          const pending = this.pending();
          this.pending.set(null);
          if (pending === 'buy') {
            this.buyNow();
          } else if (pending === 'add') {
            this.addToCart();
          }
        } else {
          this.failed.set(true);
          this.pending.set(null);
        }
      },
      error: () => { this.failed.set(true); this.pending.set(null); },
    });
  }

  select(v: Variant): void {
    this.chosenSizeMl.set(v.packSizeMl);
    this.qty.set(Math.max(1, Math.min(this.qty(), Math.max(v.sellableQty, 1))));
    this.added.set(false);
  }

  changeQty(delta: number): void {
    const max = this.variant()?.sellableQty ?? 1;
    this.qty.update(q => Math.max(1, Math.min(q + delta, max)));
  }

  addToCart(): void {
    if (!this.confirmed()) {
      // Never order against fallback data: queue the click and (re)try the API.
      this.pending.set('add');
      if (this.failed()) {
        this.load();
      }
      return;
    }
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
    if (!this.confirmed()) {
      this.pending.set('buy');
      if (this.failed()) {
        this.load();
      }
      return;
    }
    const v = this.variant();
    if (!v || v.sellableQty <= 0) {
      return;
    }
    this.addToCart();
    this.router.navigate(['/checkout']);
  }

  track(code: string): void {
    this.router.navigate(['/track', code]);
  }
}
