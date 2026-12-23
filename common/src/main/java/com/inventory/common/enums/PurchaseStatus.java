package com.inventory.common.enums;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Lifecycle of a purchase request.
 *
 * DRAFT     -> SUBMITTED | CANCELLED
 * SUBMITTED -> RECEIVED  | CANCELLED
 * RECEIVED and CANCELLED are final.
 */
public enum PurchaseStatus {
    DRAFT,
    SUBMITTED,
    RECEIVED,
    CANCELLED;

    /** Statuses that count as an "open" purchase request for a product. */
    public static final List<PurchaseStatus> OPEN_STATUSES = List.of(DRAFT, SUBMITTED);

    public boolean isOpen() {
        return this == DRAFT || this == SUBMITTED;
    }

    public Set<PurchaseStatus> allowedNext() {
        return switch (this) {
            case DRAFT -> EnumSet.of(SUBMITTED, CANCELLED);
            case SUBMITTED -> EnumSet.of(RECEIVED, CANCELLED);
            case RECEIVED, CANCELLED -> EnumSet.noneOf(PurchaseStatus.class);
        };
    }

    public boolean canTransitionTo(PurchaseStatus next) {
        return allowedNext().contains(next);
    }
}
