package com.medibridge.model.enums;

/**
 * Supply order lifecycle state machine: Requested -> Dispatched -> Delivered.
 */
public enum OrderStatus {
    REQUESTED("Requested"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public OrderStatus next() {
        return switch (this) {
            case REQUESTED -> DISPATCHED;
            case DISPATCHED, DELIVERED -> DELIVERED;
        };
    }

    public static OrderStatus fromLabel(String label) {
        if (label == null) return REQUESTED;
        for (OrderStatus s : values()) {
            if (s.label.equalsIgnoreCase(label.trim())) {
                return s;
            }
        }
        return REQUESTED;
    }
}
