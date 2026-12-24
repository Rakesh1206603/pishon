package in.pishon.shop.domain.enums;

/** Deliberately separate from {@link FulfilmentStatus} - money and parcels move independently. */
public enum PaymentStatus {
    /** Nothing collected yet. Normal resting state for a COD order. */
    PENDING,
    /** Customer claims to have paid by UPI. Never treat this as paid. */
    AWAITING_VERIFICATION,
    PAID,
    FAILED,
    CANCELLED,
    REFUNDED,
    /** Signature verified but the figures did not reconcile. Do not dispatch. */
    NEEDS_REVIEW
}
