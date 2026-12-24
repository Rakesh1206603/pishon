package in.pishon.shop.domain;

public enum OrderStatus {
    /** Created, awaiting payment confirmation from the webhook. */
    PENDING,
    /** Webhook verified and the amount matched our own record. */
    PAID,
    FAILED,
    /** Signature was valid but something did not add up. Never dispatch these. */
    NEEDS_REVIEW
}
