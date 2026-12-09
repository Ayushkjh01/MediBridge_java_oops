package com.medibridge.model.enums;

public enum RequestUrgency {
    CRITICAL("critical", 3),
    URGENT("urgent", 2),
    PLANNED("planned", 1);

    private final String code;
    private final int weight;

    RequestUrgency(String code, int weight) {
        this.code = code;
        this.weight = weight;
    }

    public String getCode() {
        return code;
    }

    public int getWeight() {
        return weight;
    }

    public static RequestUrgency fromCode(String code) {
        if (code == null) return URGENT;
        for (RequestUrgency u : values()) {
            if (u.code.equalsIgnoreCase(code.trim())) {
                return u;
            }
        }
        return URGENT;
    }
}
