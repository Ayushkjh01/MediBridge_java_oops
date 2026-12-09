package com.medibridge.model.health;

public class PatientRangeOverride {
    private final double normalMin;
    private final double normalMax;
    private final Double amberLowMin;
    private final double amberHighMax;

    public PatientRangeOverride(double normalMin, double normalMax, Double amberLowMin, double amberHighMax) {
        this.normalMin = normalMin;
        this.normalMax = normalMax;
        this.amberLowMin = amberLowMin;
        this.amberHighMax = amberHighMax;
    }

    public double getNormalMin() { return normalMin; }
    public double getNormalMax() { return normalMax; }
    public Double getAmberLowMin() { return amberLowMin; }
    public double getAmberHighMax() { return amberHighMax; }
}
