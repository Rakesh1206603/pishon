/**
 * Minimal types for @cashfreepayments/cashfree-js, which ships none of its own.
 * Only the surface this project uses is declared.
 */
declare module '@cashfreepayments/cashfree-js' {

  export interface CashfreeCheckoutOptions {
    /** Created server-side against a server-calculated amount. */
    paymentSessionId: string;
    /** '_self' keeps the customer in the same tab; '_modal' overlays. */
    redirectTarget?: '_self' | '_blank' | '_modal' | HTMLElement;
    returnUrl?: string;
  }

  export interface CashfreeCheckoutResult {
    error?: { message?: string; code?: string };
    redirect?: boolean;
    paymentDetails?: Record<string, unknown>;
  }

  export interface Cashfree {
    checkout(options: CashfreeCheckoutOptions): Promise<CashfreeCheckoutResult>;
  }

  export function load(options: { mode: 'sandbox' | 'production' }): Promise<Cashfree>;
}
