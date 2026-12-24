import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { I18nService } from '../../core/i18n.service';
import { SettingsService } from '../../core/settings.service';
import { MoneyPipe } from '../../core/money.pipe';

@Component({
  selector: 'app-cart',
  imports: [RouterLink, FormsModule, MoneyPipe],
  templateUrl: './cart.html',
  styleUrl: './cart.css',
})
export class CartPage {
  private readonly api = inject(ApiService);
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);

  readonly couponInput = signal('');
  readonly couponMessage = signal<string | null>(null);
  readonly couponValid = signal(false);
  readonly discountPaise = signal(0);
  readonly checking = signal(false);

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

  /** The server re-prices everything at checkout; this is display only. */
  applyCoupon(): void {
    const code = this.couponInput().trim();
    if (!code) {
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
