package com.medibridge.model.enums;

import java.util.List;
import java.util.Map;

/**
 * Blood group enum encapsulating the whole-blood compatibility matrix.
 */
public enum BloodGroup {
    A_POS("A+"),
    A_NEG("A-"),
    B_POS("B+"),
    B_NEG("B-"),
    AB_POS("AB+"),
    AB_NEG("AB-"),
    O_POS("O+"),
    O_NEG("O-"),
    UNSURE("unsure");

    private static final Map<BloodGroup, List<BloodGroup>> COMPATIBLE_DONORS = Map.of(
        O_NEG, List.of(O_NEG),
        O_POS, List.of(O_POS, O_NEG),
        A_NEG, List.of(A_NEG, O_NEG),
        A_POS, List.of(A_POS, A_NEG, O_POS, O_NEG),
        B_NEG, List.of(B_NEG, O_NEG),
        B_POS, List.of(B_POS, B_NEG, O_POS, O_NEG),
        AB_NEG, List.of(AB_NEG, A_NEG, B_NEG, O_NEG),
        AB_POS, List.of(AB_POS, AB_NEG, A_POS, A_NEG, B_POS, B_NEG, O_POS, O_NEG),
        UNSURE, List.of(O_NEG, O_POS)
    );

    private final String label;

    BloodGroup(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean canDonateTo(BloodGroup needed) {
        if (this == UNSURE) return false;
        List<BloodGroup> allowed = COMPATIBLE_DONORS.getOrDefault(needed, List.of());
        return allowed.contains(this);
    }

    public List<BloodGroup> getCompatibleDonorGroups() {
        if (this == UNSURE) {
            return List.of(O_NEG, O_POS, A_POS, B_POS);
        }
        return COMPATIBLE_DONORS.getOrDefault(this, List.of());
    }

    public static BloodGroup fromLabel(String label) {
        if (label == null) return UNSURE;
        for (BloodGroup bg : values()) {
            if (bg.label.equalsIgnoreCase(label.trim())) {
                return bg;
            }
        }
        return UNSURE;
    }
}
