package com.kilimochain.api.enums;

public enum FarmerStatus {
    ACTIVE("Active farmer"),
    INACTIVE("Inactive farmer"),
    SUSPENDED("Account suspended"),
    REJECTED("Account rejected");

    private final String displayName;

    FarmerStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
