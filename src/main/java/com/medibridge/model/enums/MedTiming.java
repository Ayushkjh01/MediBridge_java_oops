package com.medibridge.model.enums;

public enum MedTiming {
    MORNING("morning"),
    AFTERNOON("afternoon"),
    EVENING("evening"),
    NIGHT("night");

    private final String code;

    MedTiming(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static MedTiming fromCode(String code) {
        if (code == null) return MORNING;
        for (MedTiming t : values()) {
            if (t.code.equalsIgnoreCase(code.trim())) {
                return t;
            }
        }
        return MORNING;
    }
}
