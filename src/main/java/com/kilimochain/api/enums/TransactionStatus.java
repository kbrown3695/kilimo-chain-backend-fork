package com.kilimochain.api.enums;

public enum TransactionStatus {
    PENDING("Awaiting payment confirmation"),
    COMPLETED("Payment successful"),
    FAILED("Payment failed"),
    REFUNDED("Amount refunded to buyer");

    private final String displayName;

    TransactionStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
