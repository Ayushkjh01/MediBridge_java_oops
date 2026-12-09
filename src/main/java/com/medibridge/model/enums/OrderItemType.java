package com.medibridge.model.enums;

public enum OrderItemType {
    MEDICINE("medicine"),
    LAB_TEST("lab_test"),
    EQUIPMENT("equipment");

    private final String code;

    OrderItemType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static OrderItemType fromCode(String code) {
        if (code == null) return MEDICINE;
        for (OrderItemType t : values()) {
            if (t.code.equalsIgnoreCase(code.trim())) {
                return t;
            }
        }
        return MEDICINE;
    }
}
