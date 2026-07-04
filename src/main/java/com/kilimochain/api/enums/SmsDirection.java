package com.kilimochain.api.enums;

public enum SmsDirection {
    INBOUND("Incoming farmer command"),
    OUTBOUND("Outgoing notification");

    private final String displayName;

    SmsDirection(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
