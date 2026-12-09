package com.medibridge.model.enums;

public enum UserRole {
    DOCTOR("doctor"),
    PATIENT("patient"),
    VILLAGE_HEALTH_WORKER("chw");

    private final String code;

    UserRole(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static UserRole fromCode(String code) {
        if (code == null) return PATIENT;
        for (UserRole role : values()) {
            if (role.code.equalsIgnoreCase(code.trim())) {
                return role;
            }
        }
        return PATIENT;
    }
}
