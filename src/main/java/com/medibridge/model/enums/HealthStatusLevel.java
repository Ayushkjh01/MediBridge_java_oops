package com.medibridge.model.enums;

public enum HealthStatusLevel {
    GREEN("green", "Normal / Looks good"),
    AMBER("amber", "Keep an eye on this"),
    RED("red", "Talk to your doctor soon");

    private final String code;
    private final String label;

    HealthStatusLevel(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static HealthStatusLevel fromCode(String code) {
        if (code == null) return GREEN;
        for (HealthStatusLevel level : values()) {
            if (level.code.equalsIgnoreCase(code.trim())) {
                return level;
            }
        }
        return GREEN;
    }
}
