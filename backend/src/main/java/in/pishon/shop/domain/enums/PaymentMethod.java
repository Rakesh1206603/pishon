package in.pishon.shop.domain.enums;

public enum PaymentMethod {
    /** Cash on delivery. Needs no gateway at all. */
    COD,
    /** Direct merchant UPI. Customer submits a UTR; a human verifies it. */
    UPI_MANUAL,
    /** Cashfree hosted checkout, confirmed by signed webhook. */
    CASHFREE
}
