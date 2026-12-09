package com.medibridge.model.enums;

public enum RiskLevel {
    CRITICAL("critical"),
    MODERATE("moderate"),
    STABLE("stable");

    private final String code;

    RiskLevel(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static RiskLevel fromCode(String code) {
        if (code == null) return STABLE;
        for (RiskLevel level : values()) {
            if (level.code.equalsIgnoreCase(code.trim())) {
                return level;
            }
        }
        return STABLE;
    }
}
