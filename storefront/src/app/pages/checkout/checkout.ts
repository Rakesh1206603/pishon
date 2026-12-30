import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { SettingsService } from '../../core/settings.service';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { ApiError, OrderSummary, PaymentMethod } from '../../core/models';
import { bottleImage } from '../../core/catalog';
import { AuthService } from '../../core/auth.service';
import { VisitService } from '../../core/visit.service';
import { load } from '@cashfreepayments/cashfree-js';

interface Field {
  name: string;
  label: string;
  type?: string;
  autocomplete?: string;
  inputmode?: string;
  maxlength?: number;
  required?: boolean;
}

const CONTACT: Field[] = [
  { name: 'fullName', label: 'co.fullName', autocomplete: 'name', required: true },
  { name: 'mobile', label: 'co.mobile', type: 'tel', autocomplete: 'tel', inputmode: 'numeric', maxlength: 10, required: true },
];

const ADDRESS: Field[] = [
  { name: 'houseNo', label: 'co.houseNo', autocomplete: 'address-line1', required: true },
  { name: 'street', label: 'co.street', autocomplete: 'address-line2', required: true },
  { name: 'area', label: 'co.area', autocomplete: 'address-level3', required: true },
  { name: 'pincode', label: 'co.pincode', autocomplete: 'postal-code', inputmode: 'numeric', maxlength: 6, required: true },
  { name: 'city', label: 'co.city', autocomplete: 'address-level2', required: true },
  { name: 'district', label: 'co.district', required: true },
  { name: 'state', label: 'co.state', autocomplete: 'address-level1', required: true },
];

const OPTIONAL: Field[] = [
  { name: 'email', label: 'co.email', type: 'email', autocomplete: 'email' },
  { name: 'altMobile', label: 'co.altMobile', type: 'tel', inputmode: 'numeric', maxlength: 10 },
  { name: 'building', label: 'co.building' },
  { name: 'landmark', label: 'co.landmark' },
  { name: 'deliveryInstructions', label: 'co.instructions' },
];

@Component({
  selector: 'app-checkout',
  imports: [ReactiveFormsModule, RouterLink, MoneyPipe],
  templateUrl: './checkout.html',
  styleUrl: './checkout.css',
})
export class CheckoutPage implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthService);
  private readonly visits = inject(VisitService);
  readonly bottleImage = bottleImage;
  readonly showOptional = signal(false);

  groups() {
    return [
      { title: 'co.contact', fields: CONTACT },
      { title: 'co.address', fields: ADDRESS },
      ...(this.showOptional() ? [{ title: 'co.optionalHeading', fields: OPTIONAL }] : []),
    ];
  }

  readonly step = signal<'details' | 'review'>('details');
  readonly submitting = signal(false);
  /** True only once live price/stock have been rechecked for this cart. */
  readonly verified = signal(false);
  readonly verifyFailed = signal(false);
  readonly serverError = signal<string | null>(null);
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly payMethod = signal<PaymentMethod>('COD');

  /**
   * Generated once per checkout attempt. Resubmitting with the same key returns
   * the original order instead of creating a duplicate.
   */
  private idempotencyKey = crypto.randomUUID();

  readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.minLength(2)]],
    mobile: ['', [Validators.required, Validators.pattern(/^[6-9]\d{9}$/)]],
    altMobile: ['', [Validators.pattern(/^$|^[6-9]\d{9}$/)]],
    email: ['', [Validators.email]],
    houseNo: ['', Validators.required],
    building: [''],
    street: ['', Validators.required],
    area: ['', Validators.required],
    landmark: [''],
    city: ['', Validators.required],
    district: ['', Validators.required],
    state: ['Tamil Nadu', Validators.required],
    pincode: ['', [Validators.required, Validators.pattern(/^[1-9]\d{5}$/)]],
    deliveryInstructions: [''],
  });

  readonly shippingPaise = computed(() => {
    const s = this.settings.settings();
    if (!s) {
      return 0;
    }
    return this.cart.subtotalPaise() >= s.freeShippingAbovePaise ? 0 : s.flatShippingPaise;
  });

  readonly totalPaise = computed(() => this.cart.subtotalPaise() + this.shippingPaise());

  /** GST is contained within the inclusive price, not added to it. */
  readonly gstPaise = computed(() => {
    const sub = this.cart.subtotalPaise();
    return sub - Math.round((sub * 10000) / 10500);
  });

  ngOnInit(): void {
    if (this.cart.isEmpty()) {
      this.router.navigate(['/cart']);
      return;
    }
    this.verifyCart();
    const s = this.settings.settings();
    if (s && !s.codEnabled) {
      this.payMethod.set(s.upiManualEnabled ? 'UPI_MANUAL' : 'CASHFREE');
    }
  }

  /**
   * Rechecks the cart against live prices and stock before an order can be
   * placed. The server also prices the order itself; this stops the customer
   * confirming a total that no longer matches what they will be charged.
   */
  verifyCart(): void {
    this.verifyFailed.set(false);
    this.api.products().subscribe({
      next: list => {
        this.cart.reconcileStock(list);
        if (this.cart.isEmpty()) {
          this.serverError.set('Not enough stock for your order. Please check your cart.');
          this.router.navigate(['/cart']);
          return;
        }
        this.verified.set(true);
      },
      error: () => this.verifyFailed.set(true),
    });
  }

  invalid(name: string): boolean {
    const c = this.form.get(name);
    return !!c && c.invalid && (c.dirty || c.touched);
  }

  errorFor(name: string): string | null {
    const server = this.fieldErrors()['address.' + name];
    if (server) {
      return this.i18n.server(server);
    }
    const c = this.form.get(name);
    if (!c || !this.invalid(name)) {
      return null;
    }
    if (c.hasError('required')) {
      return this.i18n.t('co.required');
    }
    if (c.hasError('email')) {
      return this.i18n.t('co.badEmail');
    }
    if (c.hasError('minlength')) {
      return this.i18n.t('co.shortName');
    }
    if (c.hasError('pattern')) {
      return this.i18n.t(name === 'pincode' ? 'co.badPin' : 'co.badMobile');
    }
    return this.i18n.t('co.checkField');
  }

  goToReview(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      // A hidden optional field can be the problem, so open the section first.
      if (OPTIONAL.some(f => this.form.get(f.name)?.invalid)) {
        this.showOptional.set(true);
      }
      // Bring the first problem into view rather than silently refusing.
      setTimeout(() => document.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus());
      return;
    }
    this.serverError.set(null);
    this.step.set('review');
    this.visits.record('REVIEW');
    window.scrollTo(0, 0);
  }

  placeOrder(): void {
    if (this.submitting() || !this.verified()) {
      return;
    }
    this.submitting.set(true);
    this.serverError.set(null);
    this.fieldErrors.set({});

    this.api.placeOrder({
      items: this.cart.lines().map(l => ({ variantId: l.variantId, quantity: l.quantity })),
      address: this.form.getRawValue(),
      paymentMethod: this.payMethod(),
      idempotencyKey: this.idempotencyKey,
    }).subscribe({
      next: order => {
        this.visits.record('ORDER');
        this.cart.clear();

        if (order.paymentMethod === 'CASHFREE' && order.paymentSessionId) {
          this.openCashfree(order);
          return;
        }
        // COD and direct UPI finish on the confirmation page.
        this.router.navigate(['/order/confirmed', order.orderRef], {
          state: { order },
        });
      },
      error: err => {
        const body = err.error as ApiError | undefined;
        this.serverError.set(body?.message ?? 'We could not place your order. Please try again.');
        if (body?.fieldErrors) {
          this.fieldErrors.set(body.fieldErrors);
          if (OPTIONAL.some(f => body.fieldErrors!['address.' + f.name])) {
            this.showOptional.set(true);
          }
          this.step.set('details');
        }
        this.submitting.set(false);
      },
    });
  }

  /**
   * Hands the browser to Cashfree's hosted checkout. The session ID is created
   * server-side against a price the server calculated, so the amount cannot be
   * altered here. Cashfree then returns the customer to /order/processing,
   * which waits for the signed webhook rather than trusting the redirect.
   */
  private async openCashfree(order: OrderSummary): Promise<void> {
    try {
      const cashfree = await load({ mode: 'production' });
      await cashfree.checkout({
        paymentSessionId: order.paymentSessionId!,
        redirectTarget: '_self',
      });
    } catch {
      // The order exists and is PENDING either way, so send them somewhere
      // they can see it rather than leaving a dead button.
      this.serverError.set(
        'We could not open the payment page. Your order is saved — please use the tracking link, or contact us.');
      this.submitting.set(false);
      this.router.navigate(['/order/confirmed', order.orderRef], { state: { order } });
    }
  }

  addressPreview(): string[] {
    const v = this.form.getRawValue();
    return [
      v.fullName,
      [v.houseNo, v.building].filter(Boolean).join(', '),
      v.street,
      v.area,
      this.landmarkLine(v.landmark),
      `${v.city}, ${v.district}`,
      `${v.state} - ${v.pincode}`,
    ].filter(Boolean);
  }

  /**
   * Customers usually type the preposition themselves ("Near bus stand"), so
   * prepending one unconditionally would read "Near Near bus stand" — the same
   * duplication the shipping label had.
   */
  private landmarkLine(landmark: string): string {
    const value = landmark.trim();
    if (!value) {
      return '';
    }
    const lower = value.toLowerCase();
    const prefixes = ['near', 'opp', 'opposite', 'behind', 'beside', 'next to',
                      'above', 'below', 'in front of'];
    return prefixes.some(p => lower.startsWith(p)) ? value : this.i18n.t('co.near', { place: value });
  }
}
