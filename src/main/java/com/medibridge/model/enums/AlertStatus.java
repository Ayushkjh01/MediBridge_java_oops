package com.medibridge.model.enums;

public enum AlertStatus {
    QUEUED("Queued"),
    SENT("Sent"),
    DELIVERED("Delivered"),
    FAILED("Failed"),
    PREVIEW_ONLY("Preview only");

    private final String label;

    AlertStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
