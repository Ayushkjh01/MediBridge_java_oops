package com.medibridge.model.enums;

public enum EligibilityStatus {
    ELIGIBLE("eligible"),
    NOT_ELIGIBLE("not_eligible"),
    ASK_DOCTOR("ask_doctor");

    private final String code;

    EligibilityStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
