package com.staysphere.enums;

public enum PurchaseOrderStatus {
    DRAFT,
    PENDING_APPROVAL,
    APPROVED,
    ORDERED,
    PARTIALLY_RECEIVED,
    RECEIVED,
    CANCELLED;

    public boolean isReceivable() {
        return this == APPROVED || this == ORDERED || this == PARTIALLY_RECEIVED;
    }
}
