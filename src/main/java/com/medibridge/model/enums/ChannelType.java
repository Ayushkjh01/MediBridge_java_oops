package com.medibridge.model.enums;

public enum ChannelType {
    APP("app"),
    WHATSAPP("whatsapp"),
    SMS("sms"),
    BOTH("both"),
    CHW("chw");

    private final String code;

    ChannelType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static ChannelType fromCode(String code) {
        if (code == null) return WHATSAPP;
        for (ChannelType c : values()) {
            if (c.code.equalsIgnoreCase(code.trim())) {
                return c;
            }
        }
        return WHATSAPP;
    }
}
