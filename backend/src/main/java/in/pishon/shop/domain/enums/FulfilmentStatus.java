package in.pishon.shop.domain.enums;

import java.util.List;
import java.util.Set;

public enum FulfilmentStatus {
    NEW_ORDER,
    CONFIRMED,
    PACKING,
    READY_TO_DISPATCH,
    SHIPPED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED,
    RETURNED;

    /** Guards the workflow so an order cannot skip from, say, NEW_ORDER to DELIVERED. */
    public Set<FulfilmentStatus> allowedNext() {
        return switch (this) {
            case NEW_ORDER -> Set.copyOf(List.of(CONFIRMED, CANCELLED));
            case CONFIRMED -> Set.copyOf(List.of(PACKING, CANCELLED));
            case PACKING -> Set.copyOf(List.of(READY_TO_DISPATCH, CANCELLED));
            case READY_TO_DISPATCH -> Set.copyOf(List.of(SHIPPED, CANCELLED));
            case SHIPPED -> Set.copyOf(List.of(OUT_FOR_DELIVERY, DELIVERED, RETURNED));
            case OUT_FOR_DELIVERY -> Set.copyOf(List.of(DELIVERED, RETURNED));
            case DELIVERED -> Set.copyOf(List.of(RETURNED));
            case CANCELLED, RETURNED -> Set.of();
        };
    }

    public boolean canMoveTo(FulfilmentStatus next) {
        return allowedNext().contains(next);
    }

    /** Stock is returned to shelf for these. */
    public boolean restoresStock() {
        return this == CANCELLED || this == RETURNED;
    }
}
