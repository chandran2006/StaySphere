package com.staysphere.enums;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED,
    NO_SHOW;

    /** Statuses that still hold the room for their date range. */
    public boolean holdsRoom() {
        return this == PENDING || this == CONFIRMED || this == CHECKED_IN;
    }
}
