import { Injectable, inject } from '@angular/core';
import { AuthService } from './auth.service';

export type Step = 'VISIT' | 'PRODUCT' | 'CART' | 'CHECKOUT' | 'REVIEW' | 'ORDER';

const KEY = 'pishon.visitor';

/**
 * Notes how far an anonymous visitor got, for the owner's Visitors page.
 * Only a random id and a step name are sent: no name, mobile or address.
 */
@Injectable({ providedIn: 'root' })
export class VisitService {
  private readonly auth = inject(AuthService);
  private id: string | null = null;

  /** Called on every page change. */
  page(url: string): void {
    if (url.startsWith('/admin')) {
      return;
    }
    this.record('VISIT');
    if (url.startsWith('/product/')) {
      this.record('PRODUCT');
    } else if (url.startsWith('/cart')) {
      this.record('CART');
    } else if (url.startsWith('/checkout')) {
      this.record('CHECKOUT');
    }
  }

  record(step: Step): void {
    // The owner looking at their own shop is not a customer.
    if (this.auth.isLoggedIn()) {
      return;
    }
    try {
      // keepalive lets the last step arrive even if the browser leaves for payment.
      fetch('/api/visits', {
        method: 'POST',
        keepalive: true,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ visitorId: this.visitorId(), step }),
      }).catch(() => { /* counting must never disturb shopping */ });
    } catch {
      /* same */
    }
  }

  private visitorId(): string {
    if (this.id) {
      return this.id;
    }
    try {
      this.id = localStorage.getItem(KEY);
    } catch { /* storage unavailable */ }
    if (!this.id) {
      this.id = crypto.randomUUID();
      try {
        localStorage.setItem(KEY, this.id);
      } catch { /* counted once per page load instead */ }
    }
    return this.id;
  }
}
