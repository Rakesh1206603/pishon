import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { I18nService } from '../../core/i18n.service';
import { SettingsService } from '../../core/settings.service';
import { MoneyPipe } from '../../core/money.pipe';
import { RevealDirective } from '../../core/reveal.directive';
import { Product } from '../../core/models';

@Component({
  selector: 'app-home',
  imports: [RouterLink, FormsModule, MoneyPipe, RevealDirective],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class HomePage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);

  readonly product = signal<Product | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly qty = signal(1);
  readonly added = signal(false);
  readonly openFaq = signal<number | null>(0);
  readonly trackCode = signal('');

  readonly variant = computed(() => this.product()?.variants[0] ?? null);

  readonly lineTotal = computed(() => {
    const v = this.variant();
    return v ? v.salePricePaise * this.qty() : 0;
  });

  readonly shipsFree = computed(() => {
    const threshold = this.settings.settings()?.freeShippingAbovePaise ?? 0;
    return this.lineTotal() >= threshold;
  });

  /** Split into base oils and infusions, as the design template presents them. */
  readonly baseOils = [
    { key: 'ing.almond', art: '/art/almond.svg' },
    { key: 'ing.castor', art: '/art/castor.svg' },
  ];

  /** Three of the 28 shown; the panel says how many more there are. */
  readonly infusions = [
    { key: 'ing.bhringraj', art: '/art/bhringraj.svg' },
    { key: 'ing.curry', art: '/art/curry-leaf.svg' },
    { key: 'ing.hibiscus', art: '/art/hibiscus.svg' },
  ];

  readonly steps = [1, 2, 3];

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

  toggleFaq(i: number): void {
    this.openFaq.set(this.openFaq() === i ? null : i);
  }

  track(): void {
    const code = this.trackCode().trim();
    if (code) {
      this.router.navigate(['/track', code]);
    }
  }

  /** Answers come from real settings; nothing is invented about delivery or returns. */
  faqs(): { q: string; a: string }[] {
    const s = this.settings.settings();
    const free = s ? (s.freeShippingAbovePaise / 100).toFixed(0) : '499';
    const flat = s ? (s.flatShippingPaise / 100).toFixed(0) : '59';
    const policyPublished = !!s && s.returnPolicy !== 'NOT_SET' && !!s.returnPolicy.trim();

    return [
      { q: this.i18n.t('faq.q1'), a: this.i18n.t('faq.a1') },
      { q: this.i18n.t('faq.q0'), a: this.i18n.t('faq.a0') },
      { q: this.i18n.t('faq.q2'), a: this.i18n.t('faq.a2', { flat, free }) },
      { q: this.i18n.t('faq.q3'), a: this.i18n.t('faq.a3') },
      {
        q: this.i18n.t('faq.q4'),
        // The owner's own policy text wins; it is not translated automatically.
        a: policyPublished ? s!.returnPolicy : this.i18n.t('faq.a4'),
      },
    ];
  }

  /** Product copy falls back to English when no Tamil version is set in admin. */
  productName(): string {
    const p = this.product();
    return this.i18n.pick(p?.name, p?.nameTa);
  }
}
