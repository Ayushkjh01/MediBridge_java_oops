package com.medibridge.model.enums;

public enum HealthParamKey {
    SYSTOLIC_BP("systolicBP"),
    DIASTOLIC_BP("diastolicBP"),
    FASTING_SUGAR("fastingSugar"),
    POST_MEAL_SUGAR("postMealSugar"),
    HBA1C("hba1c"),
    HEART_RATE("heartRate"),
    TEMPERATURE_F("temperatureF"),
    SPO2("spo2"),
    BMI("bmi"),
    CHOLESTEROL("cholesterol"),
    HEMOGLOBIN("hemoglobin"),
    CREATININE("creatinine");

    private final String key;

    HealthParamKey(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public static HealthParamKey fromKey(String key) {
        if (key == null) return SYSTOLIC_BP;
        for (HealthParamKey p : values()) {
            if (p.key.equalsIgnoreCase(key.trim())) {
                return p;
            }
        }
        return SYSTOLIC_BP;
    }
}
