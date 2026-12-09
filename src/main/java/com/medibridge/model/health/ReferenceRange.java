package com.medibridge.model.health;

import com.medibridge.model.enums.HealthParamKey;

/**
 * Immutable clinical reference range definition for Simple Health View.
 */
public class ReferenceRange {
    private final HealthParamKey key;
    private final String medicalName;
    private final String unit;
    private final double minScale;
    private final double maxScale;
    private final double normalMin;
    private final double normalMax;
    private final Double amberLowMin;
    private final double amberHighMax;
    private final String plainNormalRange;
    private final String category; // vitals or labs

    public ReferenceRange(HealthParamKey key, String medicalName, String unit,
                          double minScale, double maxScale, double normalMin, double normalMax,
                          Double amberLowMin, double amberHighMax, String plainNormalRange, String category) {
        this.key = key;
        this.medicalName = medicalName;
        this.unit = unit;
        this.minScale = minScale;
        this.maxScale = maxScale;
        this.normalMin = normalMin;
        this.normalMax = normalMax;
        this.amberLowMin = amberLowMin;
        this.amberHighMax = amberHighMax;
        this.plainNormalRange = plainNormalRange;
        this.category = category;
    }

    public HealthParamKey getKey() { return key; }
    public String getMedicalName() { return medicalName; }
    public String getUnit() { return unit; }
    public double getMinScale() { return minScale; }
    public double getMaxScale() { return maxScale; }
    public double getNormalMin() { return normalMin; }
    public double getNormalMax() { return normalMax; }
    public Double getAmberLowMin() { return amberLowMin; }
    public double getAmberHighMax() { return amberHighMax; }
    public String getPlainNormalRange() { return plainNormalRange; }
    public String getCategory() { return category; }
}
