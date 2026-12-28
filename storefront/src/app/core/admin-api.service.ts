import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface OrderRow {
  id: number; orderRef: string; placedAt: string; customerName: string;
  customerMobile: string; city: string; state: string; units: number;
  totalPaise: number; paymentMethod: string; paymentStatus: string;
  fulfilmentStatus: string; courierName: string | null; awbNumber: string | null;
}

export interface OrderPage {
  rows: OrderRow[]; page: number; size: number; totalElements: number; totalPages: number;
}

export type VisitStep = 'VISIT' | 'PRODUCT' | 'CART' | 'CHECKOUT' | 'REVIEW' | 'ORDER';

export interface VisitSummary {
  days: number;
  visitorsToday: number;
  visitors: number;
  steps: { step: VisitStep; visitors: number }[];
  daily: { date: string; visitors: number }[];
  journeys: { visitor: string; firstSeen: string; lastSeen: string; steps: VisitStep[] }[];
}

export interface AddressView {
  fullName: string; mobile: string; altMobile: string | null; email: string | null;
  houseNo: string; building: string | null; street: string; area: string;
  landmark: string | null; city: string; district: string; state: string;
  pincode: string; deliveryInstructions: string | null; labelBlock: string;
}

export interface ItemRow {
  productName: string; sku: string; packSizeMl: number; quantity: number;
  unitPricePaise: number; mrpPaise: number; lineTotalPaise: number; imageUrl: string | null;
}

export interface ShipmentView {
  courierName: string | null; awbNumber: string | null; courierTrackingUrl: string | null;
  weightGrams: number | null; lengthCm: number | null; widthCm: number | null;
  heightCm: number | null; dispatchDate: string | null;
  quantityVerified: boolean; capAndSealChecked: boolean; safelyPacked: boolean;
  labelAttached: boolean; pickupCompleted: boolean; checklistComplete: boolean;
  packedByAdmin: string | null;
}

export interface HistoryEntry {
  fromStatus: string | null; toStatus: string; note: string | null;
  changedBy: string; changedAt: string;
}

export interface PaymentView {
  method: string; status: string; amountPaise: number; gatewayPaymentId: string | null;
  claimedUtr: string | null; verifiedByAdmin: string | null; verifiedAt: string | null;
  failureReason: string | null;
}

export interface OrderDetail {
  id: number; orderRef: string; placedAt: string;
  subtotalPaise: number; discountPaise: number; shippingPaise: number;
  gstPaise: number; totalPaise: number; codAmountPaise: number;
  couponCode: string | null; paymentMethod: string; paymentStatus: string;
  fulfilmentStatus: string; allowedNext: string[]; adminNotes: string | null;
  trackingToken: string; address: AddressView; items: ItemRow[];
  shipment: ShipmentView | null; history: HistoryEntry[]; payments: PaymentView[];
  /** Free click-to-chat link, prefilled. Not the paid WhatsApp Business API. */
  whatsappLink: string;
}

export interface StockRow {
  sku: string; productName: string; packSizeMl: number;
  stockOnHand: number; reserved: number; sellable: number; threshold: number;
}

export interface SeriesPoint { label: string; salesPaise: number; orders: number; }
export interface ProductRevenue { productName: string; units: number; revenuePaise: number; }

export interface DashboardStats {
  totalOrders: number; newOrders: number; confirmed: number; packing: number;
  readyToDispatch: number; shipped: number; outForDelivery: number; delivered: number;
  cancelled: number; returned: number; paidOrders: number; unpaidOrders: number;
  awaitingUpiVerification: number; totalSalesPaise: number; salesTodayPaise: number;
  sales7dPaise: number; sales30dPaise: number; codPendingPaise: number;
  ordersToday: number; unreadNotifications: number;
  lowStock: StockRow[]; daily: SeriesPoint[]; byProduct: ProductRevenue[];
}

export interface ParcelRow {
  orderId: number; orderRef: string; fulfilmentStatus: string; paymentStatus: string;
  paymentMethod: string; codAmountPaise: number; customerName: string; city: string;
  state: string; pincode: string; units: number; courierName: string | null;
  awbNumber: string | null; checklistComplete: boolean; placedAt: string;
}

export interface ShipmentUpdate {
  courierName: string | null; awbNumber: string | null; courierTrackingUrl: string | null;
  weightGrams: number | null; lengthCm: number | null; widthCm: number | null;
  heightCm: number | null; dispatchDate: string | null;
}

export interface ChecklistUpdate {
  quantityVerified: boolean; capAndSealChecked: boolean; safelyPacked: boolean;
  labelAttached: boolean; pickupCompleted: boolean;
}

export interface LabelData {
  orderRef: string; placedOn: string;
  senderName: string; senderAddress: string; senderPhone: string | null;
  senderAyushLicence: string | null;
  toName: string; toAddress: string; toMobile: string; toAltMobile: string | null;
  pincode: string; units: number; contents: string;
  codAmountPaise: number; prepaid: boolean;
  courierName: string | null; awbNumber: string | null;
  weightGrams: number | null; dimensions: string | null;
}

export interface NotificationRow {
  id: number; kind: string; title: string; body: string;
  orderId: number | null; orderRef: string | null; read: boolean; createdAt: string;
}

export interface SettingsView {
  brandName: string; logoPath: string;
  businessAddressLine1: string; businessAddressLine2: string; businessCity: string;
  businessDistrict: string; businessState: string; businessPincode: string;
  supportPhone: string; whatsappNumber: string; businessEmail: string;
  gstin: string; ayushLicenceNo: string; udyamNumber: string; senderAddress: string;
  flatShippingPaise: number; freeShippingAbovePaise: number; codExtraFeePaise: number;
  codEnabled: boolean; upiManualEnabled: boolean; cashfreeEnabled: boolean;
  paymentMode: string;
  notifyEmail: boolean; notifyBrowserPush: boolean; notifySound: boolean;
  aboutUs: string;
  returnPolicy: string; privacyPolicy: string; termsAndConditions: string; shippingPolicy: string;
  readyToGoLive: boolean; missingForGoLive: string[];
}

export interface IngredientIn { sanskritName: string; englishName: string; }

export interface VariantAdminView {
  id: number; sku: string; packSizeMl: number; mrpPaise: number; salePricePaise: number;
  stockOnHand: number; reservedQty: number; sellableQty: number;
  lowStockThreshold: number; grossWeightGrams: number; active: boolean;
}

export interface ProductAdminView {
  id: number; name: string; nameTa: string | null; slug: string;
  description: string; descriptionTa: string | null;
  usageInstructions: string; usageInstructionsTa: string | null;
  hsnCode: string; ayushLicenceNo: string | null;
  ingredients: IngredientIn[];
  images: { id: number; url: string; primary: boolean }[];
  variants: VariantAdminView[];
  claimsReviewed: boolean; claimsReviewedBy: string | null;
  published: boolean; active: boolean; featured: boolean; visibleToCustomers: boolean;
}

export interface ReportBucket { label: string; salesPaise: number; orders: number; }

export interface ReportSummary {
  days: number; orders: number;
  grossSalesPaise: number; refundedPaise: number; netSalesPaise: number;
  cancelled: number; returned: number; delivered: number; codPendingPaise: number;
  salesByMethodPaise: Record<string, number>;
  ordersByMethod: Record<string, number>;
  daily: ReportBucket[]; weekly: ReportBucket[]; monthly: ReportBucket[];
}

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/admin';

  dashboard(days = 14): Observable<DashboardStats> {
    return this.http.get<DashboardStats>(`${this.base}/dashboard`, { params: { days } });
  }

  orders(opts: { q?: string; status?: string; paymentStatus?: string; page?: number }): Observable<OrderPage> {
    let params = new HttpParams().set('page', opts.page ?? 0).set('size', 20);
    if (opts.q) { params = params.set('q', opts.q); }
    if (opts.status) { params = params.set('status', opts.status); }
    if (opts.paymentStatus) { params = params.set('paymentStatus', opts.paymentStatus); }
    return this.http.get<OrderPage>(`${this.base}/orders`, { params });
  }

  order(id: number): Observable<OrderDetail> {
    return this.http.get<OrderDetail>(`${this.base}/orders/${id}`);
  }

  changeStatus(id: number, status: string, note: string): Observable<OrderDetail> {
    return this.http.post<OrderDetail>(`${this.base}/orders/${id}/status`, { status, note });
  }

  saveNotes(id: number, notes: string): Observable<void> {
    return this.http.post<void>(`${this.base}/orders/${id}/notes`, { notes });
  }

  verifyUpi(id: number, received: boolean, note: string): Observable<OrderDetail> {
    return this.http.post<OrderDetail>(`${this.base}/orders/${id}/verify-upi`, { received, note });
  }

  // ---- parcels ----
  parcelQueue(): Observable<ParcelRow[]> {
    return this.http.get<ParcelRow[]>(`${this.base}/parcels/queue`);
  }

  saveShipment(orderId: number, body: ShipmentUpdate): Observable<ParcelRow> {
    return this.http.put<ParcelRow>(`${this.base}/parcels/${orderId}/shipment`, body);
  }

  saveChecklist(orderId: number, body: ChecklistUpdate): Observable<ParcelRow> {
    return this.http.put<ParcelRow>(`${this.base}/parcels/${orderId}/checklist`, body);
  }

  labels(orderIds: number[]): Observable<LabelData[]> {
    return this.http.post<LabelData[]>(`${this.base}/parcels/labels`, { orderIds });
  }

  // ---- settings ----
  settings(): Observable<SettingsView> {
    return this.http.get<SettingsView>(`${this.base}/settings`);
  }

  saveSettings(body: SettingsView): Observable<SettingsView> {
    return this.http.put<SettingsView>(`${this.base}/settings`, body);
  }

  setPaymentMode(mode: 'TEST' | 'LIVE'): Observable<{ paymentMode: string; readyToGoLive: boolean }> {
    return this.http.post<{ paymentMode: string; readyToGoLive: boolean }>(
      `${this.base}/settings/payment-mode`, { mode });
  }

  uploadLogo(file: File): Observable<{ logoPath: string }> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<{ logoPath: string }>(`${this.base}/settings/logo`, form);
  }

  // ---- products ----
  adminProducts(): Observable<ProductAdminView[]> {
    return this.http.get<ProductAdminView[]>(`${this.base}/products`);
  }

  saveProduct(id: number, body: unknown): Observable<ProductAdminView> {
    return this.http.put<ProductAdminView>(`${this.base}/products/${id}`, body);
  }

  saveVariant(variantId: number, body: unknown): Observable<ProductAdminView> {
    return this.http.put<ProductAdminView>(`${this.base}/products/variants/${variantId}`, body);
  }

  reviewClaims(id: number, approved: boolean): Observable<ProductAdminView> {
    return this.http.post<ProductAdminView>(`${this.base}/products/${id}/claims-review`, { approved });
  }

  publishProduct(id: number, published: boolean): Observable<ProductAdminView> {
    return this.http.post<ProductAdminView>(`${this.base}/products/${id}/publish`, { published });
  }

  uploadProductImage(id: number, file: File): Observable<ProductAdminView> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<ProductAdminView>(`${this.base}/products/${id}/image`, form);
  }

  deleteProductImage(id: number, imageId: number): Observable<ProductAdminView> {
    return this.http.delete<ProductAdminView>(`${this.base}/products/${id}/image/${imageId}`);
  }

  // ---- reports ----
  reportSummary(days = 30): Observable<ReportSummary> {
    return this.http.get<ReportSummary>(`${this.base}/reports/summary`, { params: { days } });
  }

  /** CSV is fetched as a blob so the browser saves it with the server's filename. */
  downloadCsv(name: 'orders' | 'inventory' | 'products'): Observable<Blob> {
    return this.http.get(`${this.base}/reports/${name}.csv`, { responseType: 'blob' });
  }

  visits(days = 30): Observable<VisitSummary> {
    return this.http.get<VisitSummary>(`${this.base}/visits`, { params: { days } });
  }

  notifications(): Observable<{ rows: NotificationRow[]; unread: number }> {
    return this.http.get<{ rows: NotificationRow[]; unread: number }>(`${this.base}/notifications`);
  }

  unreadCount(): Observable<{ unread: number }> {
    return this.http.get<{ unread: number }>(`${this.base}/notifications/unread-count`);
  }

  markRead(id: number): Observable<void> {
    return this.http.post<void>(`${this.base}/notifications/${id}/read`, {});
  }

  markAllRead(): Observable<void> {
    return this.http.post<void>(`${this.base}/notifications/read-all`, {});
  }
}
