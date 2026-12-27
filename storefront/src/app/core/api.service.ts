import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CouponCheckResponse, OrderSummary, PlaceOrderRequest,
  Product, PublicSettings, TrackingView,
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api';

  products(): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.base}/products`);
  }

  featured(): Observable<Product[]> {
    return this.http.get<Product[]>(`${this.base}/products/featured`);
  }

  product(slug: string): Observable<Product> {
    return this.http.get<Product>(`${this.base}/products/${slug}`);
  }

  settings(): Observable<PublicSettings> {
    return this.http.get<PublicSettings>(`${this.base}/settings/public`);
  }

  placeOrder(body: PlaceOrderRequest): Observable<OrderSummary> {
    return this.http.post<OrderSummary>(`${this.base}/checkout/place-order`, body);
  }

  /** Records the customer's claimed UTR. It does not mark anything paid. */
  submitUtr(orderRef: string, utr: string): Observable<void> {
    return this.http.post<void>(`${this.base}/checkout/submit-utr`, { orderRef, utr });
  }

  validateCoupon(code: string, subtotalPaise: number): Observable<CouponCheckResponse> {
    return this.http.post<CouponCheckResponse>(`${this.base}/coupons/validate`, { code, subtotalPaise });
  }

  /**
   * Asks the server to confirm a gateway payment directly with Cashfree,
   * rather than waiting only for the webhook.
   */
  reconcile(trackingToken: string): Observable<{ paymentStatus: string }> {
    return this.http.post<{ paymentStatus: string }>(
      `${this.base}/checkout/reconcile/${trackingToken}`, {});
  }

  track(token: string): Observable<TrackingView> {
    return this.http.get<TrackingView>(`${this.base}/track/${token}`);
  }
}
