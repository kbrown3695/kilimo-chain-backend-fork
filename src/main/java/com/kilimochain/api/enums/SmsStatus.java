package com.kilimochain.api.enums;

public enum SmsStatus {
    SENT("SMS sent to gateway"),
    DELIVERED("SMS delivered to recipient"),
    FAILED("SMS delivery failed");

    private final String displayName;

    SmsStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
