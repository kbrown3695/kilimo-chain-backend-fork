package com.kilimochain.api.enums;

public enum Role {
    FARMER("Farmer - SMS-based access"),
    BUYER("Buyer - Web dashboard access"),
    ADMIN("Administrator - Full platform control");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
