import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { bottleImage } from '../../core/catalog';
import { I18nService } from '../../core/i18n.service';
import { SettingsService } from '../../core/settings.service';
import { MoneyPipe } from '../../core/money.pipe';

@Component({
  selector: 'app-cart',
  imports: [RouterLink, MoneyPipe],
  templateUrl: './cart.html',
  styleUrl: './cart.css',
})
export class CartPage implements OnInit {
  private readonly api = inject(ApiService);
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);
  readonly bottleImage = bottleImage;

  readonly couponInput = signal('');
  readonly couponMessage = signal<string | null>(null);
  readonly couponValid = signal(false);
  readonly discountPaise = signal(0);
  readonly checking = signal(false);
  /** Where the empty cart's button leads. */
  readonly productLink = signal<string[]>(['/']);

  readonly shippingPaise = computed(() => {
    const s = this.settings.settings();
    if (!s) {
      return 0;
    }
    const afterDiscount = this.cart.subtotalPaise() - this.discountPaise();
    return afterDiscount >= s.freeShippingAbovePaise ? 0 : s.flatShippingPaise;
  });

  readonly totalPaise = computed(() =>
    Math.max(0, this.cart.subtotalPaise() - this.discountPaise()) + this.shippingPaise());

  /** GST is contained within the inclusive price, not added to it. */
  readonly gstPaise = computed(() => {
    const net = Math.max(0, this.cart.subtotalPaise() - this.discountPaise());
    return net - Math.round((net * 10000) / 10500);
  });

  ngOnInit(): void {
    if (this.cart.isEmpty()) {
      this.api.products().subscribe({
        next: list => {
          if (list[0]) {
            this.productLink.set(['/product', list[0].slug]);
          }
        },
        error: () => { /* the button still leads home */ },
      });
    }
  }

  /** The server re-prices everything at checkout; this is display only. */
  applyCoupon(event: Event): void {
    event.preventDefault();
    const code = this.couponInput().trim();
    if (!code || this.checking() || this.couponValid()) {
      return;
    }
    this.checking.set(true);
    this.api.validateCoupon(code, this.cart.subtotalPaise()).subscribe({
      next: r => {
        this.couponValid.set(r.valid);
        this.couponMessage.set(r.message);
        this.discountPaise.set(r.discountPaise);
        this.checking.set(false);
      },
      error: () => {
        this.couponValid.set(false);
        this.couponMessage.set('Could not check that code right now');
        this.checking.set(false);
      },
    });
  }

  typeCoupon(event: Event): void {
    this.couponInput.set((event.target as HTMLInputElement).value);
    if (!this.couponValid()) {
      this.couponMessage.set(null);
    }
  }

  clearCoupon(): void {
    this.couponInput.set('');
    this.couponMessage.set(null);
    this.couponValid.set(false);
    this.discountPaise.set(0);
  }

  appliedCode(): string {
    return this.couponValid() ? this.couponInput().trim().toUpperCase() : '';
  }
}
