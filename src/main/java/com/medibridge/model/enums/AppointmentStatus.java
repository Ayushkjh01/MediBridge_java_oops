package com.medibridge.model.enums;

public enum AppointmentStatus {
    SCHEDULED("scheduled"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    private final String code;

    AppointmentStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static AppointmentStatus fromCode(String code) {
        if (code == null) return SCHEDULED;
        for (AppointmentStatus s : values()) {
            if (s.code.equalsIgnoreCase(code.trim())) {
                return s;
            }
        }
        return SCHEDULED;
    }
}
