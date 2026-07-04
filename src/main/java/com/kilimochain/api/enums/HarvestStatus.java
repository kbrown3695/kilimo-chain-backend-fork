package com.kilimochain.api.enums;

public enum HarvestStatus {
    AVAILABLE("Available for purchase"),
    REQUESTED("Purchase request received"),
    RESERVED("Reserved by buyer"),
    SOLD("Sold to buyer"),
    EXPIRED("Listing expired");

    private final String displayName;

    HarvestStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
