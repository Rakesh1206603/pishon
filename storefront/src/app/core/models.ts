export interface Ingredient {
  sanskritName: string;
  englishName: string;
}

export interface ProductImage {
  url: string;
  altText: string;
  primary: boolean;
}

export interface Variant {
  id: number;
  sku: string;
  packSizeMl: number;
  mrpPaise: number;
  salePricePaise: number;
  discountPercent: number;
  sellableQty: number;
  lowStock: boolean;
}

export interface Product {
  id: number;
  name: string;
  nameTa: string | null;
  slug: string;
  description: string;
  descriptionTa: string | null;
  usageInstructions: string;
  usageInstructionsTa: string | null;
  hsnCode: string;
  ayushLicenceNo: string | null;
  ingredients: Ingredient[];
  images: ProductImage[];
  variants: Variant[];
}

export interface PublicSettings {
  brandName: string;
  logoPath: string;
  supportPhone: string;
  whatsappNumber: string;
  businessEmail: string;
  ayushLicenceNo: string;
  udyamNumber: string;
  gstin: string;
  businessAddress: string;
  flatShippingPaise: number;
  freeShippingAbovePaise: number;
  codEnabled: boolean;
  upiManualEnabled: boolean;
  cashfreeEnabled: boolean;
  aboutUs: string;
  returnPolicy: string;
  privacyPolicy: string;
  termsAndConditions: string;
  shippingPolicy: string;
  readyToGoLive: boolean;
  missingSettings: string[];
}

export type PaymentMethod = 'COD' | 'UPI_MANUAL' | 'CASHFREE';

export interface AddressInput {
  fullName: string;
  mobile: string;
  altMobile?: string;
  email?: string;
  houseNo: string;
  building?: string;
  street: string;
  area: string;
  landmark?: string;
  city: string;
  district: string;
  state: string;
  pincode: string;
  deliveryInstructions?: string;
}

export interface PlaceOrderRequest {
  items: { variantId: number; quantity: number }[];
  address: AddressInput;
  paymentMethod: PaymentMethod;
  couponCode?: string;
  idempotencyKey: string;
}

export interface OrderSummary {
  orderRef: string;
  trackingToken: string;
  subtotalPaise: number;
  discountPaise: number;
  shippingPaise: number;
  gstPaise: number;
  totalPaise: number;
  paymentMethod: string;
  paymentStatus: string;
  fulfilmentStatus: string;
  paymentSessionId: string | null;
  upiLink: string | null;
  duplicate: boolean;
}

export interface TrackingView {
  orderRef: string;
  fulfilmentStatus: string;
  paymentStatus: string;
  totalPaise: number;
  customerFirstName: string;
  destination: string;
  maskedPincode: string;
  courierName: string | null;
  awbNumber: string | null;
  courierTrackingUrl: string | null;
  placedAt: string;
  timeline: { status: string; note: string | null; at: string }[];
}

export interface CouponCheckResponse {
  valid: boolean;
  message: string;
  discountPaise: number;
}

/** Shape the backend's GlobalExceptionHandler returns. */
export interface ApiError {
  timestamp: string;
  status: number;
  message: string;
  fieldErrors?: Record<string, string>;
}
