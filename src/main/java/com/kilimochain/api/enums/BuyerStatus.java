package com.kilimochain.api.enums;

public enum BuyerStatus {
    ACTIVE("Active account"),
    INACTIVE("Inactive account"),
    SUSPENDED("Account suspended"),
    REJECTED("Account rejected");

    private final String displayName;

    BuyerStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
