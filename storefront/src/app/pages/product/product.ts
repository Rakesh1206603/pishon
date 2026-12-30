import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import {
  FALLBACK_FREE_SHIPPING_ABOVE_PAISE, FALLBACK_PRODUCT, FALLBACK_WHATSAPP_NUMBER,
  bottleImage, bySize, defaultVariant, herbs, moreHerbs, uploadedImages,
} from '../../core/catalog';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { Product, Variant } from '../../core/models';
import { SettingsService } from '../../core/settings.service';
import { setting, whatsappLink } from '../../core/settings-value';

@Component({
  selector: 'app-product',
  imports: [RouterLink, MoneyPipe],
  templateUrl: './product.html',
  styleUrl: './product.css',
})
export class ProductPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);

  /**
   * Starts as the instant-render fallback (for the known slug) so size, price
   * and the buy buttons are on screen immediately; replaced by live API data
   * when it arrives. Nothing can be added to the cart until `confirmed`.
   */
  readonly product = signal<Product | null>(null);
  readonly selected = signal<Variant | null>(null);
  readonly qty = signal(1);
  readonly activeImage = signal(0);
  readonly confirmed = signal(false);
  readonly failed = signal(false);
  readonly notFound = signal(false);
  readonly added = signal(false);
  /** A buy/add click made while waiting for the API, run once it confirms. */
  private readonly pending = signal<'add' | 'buy' | null>(null);

  readonly sizes = computed(() => bySize(this.product()));
  readonly photos = computed(() => uploadedImages(this.product()));
  readonly herbList = computed(() => herbs(this.product()?.ingredients, this.i18n.lang()));
  readonly more = computed(() => moreHerbs(this.herbList()));
  readonly licence = computed(() => setting(this.settings.settings()?.ayushLicenceNo));

  readonly image = computed(() =>
    this.photos()[this.activeImage()] ?? bottleImage(this.selected()?.packSizeMl ?? 1000));

  readonly name = computed(() => this.i18n.pick(this.product()?.name, this.product()?.nameTa));
  /** The name in the other language, shown beneath the heading. */
  readonly otherName = computed(() =>
    this.i18n.isTamil() ? this.product()?.name : this.product()?.nameTa);

  readonly lineTotal = computed(() => {
    const v = this.selected();
    return v ? v.salePricePaise * this.qty() : 0;
  });

  readonly freeShippingGap = computed(() => {
    const threshold = this.settings.settings()?.freeShippingAbovePaise
      ?? FALLBACK_FREE_SHIPPING_ABOVE_PAISE;
    return Math.max(0, threshold - this.lineTotal());
  });

  readonly whatsapp = computed(() =>
    whatsappLink(setting(this.settings.settings()?.whatsappNumber)
      || FALLBACK_WHATSAPP_NUMBER));

  constructor() {
    const title = inject(Title);
    effect(() => {
      if (this.name()) {
        title.setTitle(`${this.name()} | Pishon`);
      }
    });
  }

  ngOnInit(): void {
    const slug = this.route.snapshot.paramMap.get('slug')!;
    if (slug === FALLBACK_PRODUCT.slug) {
      this.product.set(FALLBACK_PRODUCT);
      this.selected.set(defaultVariant(FALLBACK_PRODUCT));
    }
    this.load();
  }

  /** Fetches live price/stock in the background; also the retry action. */
  load(): void {
    const slug = this.route.snapshot.paramMap.get('slug')!;
    this.failed.set(false);
    this.api.product(slug).subscribe({
      next: p => {
        const chosenSizeMl = this.selected()?.packSizeMl;
        this.product.set(p);
        this.selected.set(
          bySize(p).find(v => v.packSizeMl === chosenSizeMl) ?? defaultVariant(p));
        this.confirmed.set(true);
        const v = this.selected();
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
      },
      error: err => {
        this.pending.set(null);
        if (err?.status === 404) {
          this.notFound.set(true);
        } else {
          // Keep the fallback prices on screen; offer retry / WhatsApp.
          this.failed.set(true);
        }
      },
    });
  }

  selectVariant(v: Variant): void {
    this.selected.set(v);
    this.qty.set(1);
  }

  /** Never lets the stepper exceed sellable stock. */
  changeQty(delta: number): void {
    const max = this.selected()?.sellableQty ?? 1;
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
    const v = this.selected();
    if (!p || !v || v.sellableQty <= 0) {
      return;
    }
    this.cart.add(p, v, this.qty());
    this.added.set(true);
    setTimeout(() => this.added.set(false), 2200);
  }

  buyNow(): void {
    if (!this.confirmed()) {
      this.pending.set('buy');
      if (this.failed()) {
        this.load();
      }
      return;
    }
    const v = this.selected();
    if (!v || v.sellableQty <= 0) {
      return;
    }
    this.addToCart();
    this.router.navigate(['/checkout']);
  }
}
