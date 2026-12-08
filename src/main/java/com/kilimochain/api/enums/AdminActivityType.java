package com.kilimochain.api.enums;

public enum AdminActivityType {
    FARMER_REGISTERED("Farmer registered"),
    BUYER_REGISTERED("Buyer registered"),
    FARMER_VERIFIED("Farmer verified"),
    BUYER_VERIFIED("Buyer verified"),
    MARKET_PRICE_CREATED("Market price created"),
    MARKET_PRICE_UPDATED("Market price updated"),
    MARKET_PRICE_DELETED("Market price deleted"),
    FARMER_STATUS_CHANGED("Farmer status changed"),
    BUYER_STATUS_CHANGED("Buyer status changed"),
    ADMIN_REGISTERED("Admin registered"),
    ADMIN_LOGIN("Admin login"),
    TRANSACTION_INITIATED("Payment initiated"),
    TRANSACTION_COMPLETED("Payment completed"),
    TRANSACTION_FAILED("Payment failed"),
    TWO_FA_ENABLED("2FA enabled"),
    TWO_FA_DISABLED("2FA disabled"),
    TWO_FA_FAILED("2FA verification failed"),
    TWO_FA_BACKUP_CODE_USED("2FA backup code used");

    private final String displayName;

    AdminActivityType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
