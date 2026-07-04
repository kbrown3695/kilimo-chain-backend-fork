package com.kilimochain.api.enums;

public enum BuyerRequestStatus {
    PENDING("Awaiting acceptance"),
    PAID("Payment completed"),
    CANCELLED("Request cancelled"),
    EXPIRED("Request expired");

    private final String displayName;

    BuyerRequestStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
