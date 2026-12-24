package in.pishon.shop.domain.enums;

public enum AdminRole {
    /** Full access, including business settings and staff management. */
    OWNER,
    /** Fulfilment only. Can see addresses to pack parcels, cannot change settings. */
    STAFF
}
