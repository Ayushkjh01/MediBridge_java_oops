package com.medibridge.model.enums;

public enum RequestStatus {
    OPEN("Open"),
    DONORS_NOTIFIED("Donors notified"),
    DONOR_CONFIRMED("Donor confirmed"),
    FULFILLED("Fulfilled"),
    EXPIRED("Expired"),
    CANCELLED("Cancelled");

    private final String label;

    RequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isActiveOpen() {
        return this == OPEN || this == DONORS_NOTIFIED || this == DONOR_CONFIRMED;
    }

    public static RequestStatus fromLabel(String label) {
        if (label == null) return OPEN;
        for (RequestStatus s : values()) {
            if (s.label.equalsIgnoreCase(label.trim())) {
                return s;
            }
        }
        return OPEN;
    }
}
