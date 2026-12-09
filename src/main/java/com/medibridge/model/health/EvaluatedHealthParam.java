package com.medibridge.model.health;

import com.medibridge.model.enums.HealthParamKey;
import com.medibridge.model.enums.HealthStatusLevel;

public class EvaluatedHealthParam {
    private final HealthParamKey key;
    private final String medicalName;
    private final String displayValue;
    private final double numericValue;
    private final String unit;
    private final HealthStatusLevel status;
    private final ReferenceRange range;
    private final double effectiveNormalMin;
    private final double effectiveNormalMax;
    private final Double effectiveAmberLowMin;
    private final double effectiveAmberHighMax;
    private final int markerPercent;
    private final String sourceLabel;
    private final String recordedAt;

    public EvaluatedHealthParam(HealthParamKey key, String medicalName, String displayValue,
                                double numericValue, String unit, HealthStatusLevel status,
                                ReferenceRange range, double effectiveNormalMin, double effectiveNormalMax,
                                Double effectiveAmberLowMin, double effectiveAmberHighMax,
                                int markerPercent, String sourceLabel, String recordedAt) {
        this.key = key;
        this.medicalName = medicalName;
        this.displayValue = displayValue;
        this.numericValue = numericValue;
        this.unit = unit;
        this.status = status;
        this.range = range;
        this.effectiveNormalMin = effectiveNormalMin;
        this.effectiveNormalMax = effectiveNormalMax;
        this.effectiveAmberLowMin = effectiveAmberLowMin;
        this.effectiveAmberHighMax = effectiveAmberHighMax;
        this.markerPercent = markerPercent;
        this.sourceLabel = sourceLabel;
        this.recordedAt = recordedAt;
    }

    public HealthParamKey getKey() { return key; }
    public String getMedicalName() { return medicalName; }
    public String getDisplayValue() { return displayValue; }
    public double getNumericValue() { return numericValue; }
    public String getUnit() { return unit; }
    public HealthStatusLevel getStatus() { return status; }
    public ReferenceRange getRange() { return range; }
    public double getEffectiveNormalMin() { return effectiveNormalMin; }
    public double getEffectiveNormalMax() { return effectiveNormalMax; }
    public Double getEffectiveAmberLowMin() { return effectiveAmberLowMin; }
    public double getEffectiveAmberHighMax() { return effectiveAmberHighMax; }
    public int getMarkerPercent() { return markerPercent; }
    public String getSourceLabel() { return sourceLabel; }
    public String getRecordedAt() { return recordedAt; }
}
