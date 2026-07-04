package com.kilimochain.api.enums;

public enum NotificationType {
    LOW_STOCK("Stock falling below threshold"),
    MARKET_PRICE_UPDATE("Market price changed"),
    BUYER_REQUEST("New purchase request received"),
    PAYMENT_CONFIRMATION("Payment completed successfully"),
    HARVEST_SOLD("Harvest sold to buyer"),
    REQUEST_CANCELLED("Purchase request was cancelled");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
