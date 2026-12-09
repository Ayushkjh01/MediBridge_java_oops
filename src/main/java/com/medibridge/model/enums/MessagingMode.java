package com.medibridge.model.enums;

public enum MessagingMode {
    DEMO("demo"),
    PHONE("phone"),
    PROVIDER("provider");

    private final String code;

    MessagingMode(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static MessagingMode fromCode(String code) {
        if (code == null) return DEMO;
        for (MessagingMode m : values()) {
            if (m.code.equalsIgnoreCase(code.trim())) {
                return m;
            }
        }
        return DEMO;
    }
}
