package com.medibridge.model.clinical;

import com.medibridge.model.enums.ChannelType;

public class VitalReading {
    private final String id;
    private final String timestamp;
    private final int systolicBP;
    private final int diastolicBP;
    private final int bloodSugar;
    private final int spo2;
    private final double temperatureF;
    private final int heartRate;
    private final ChannelType source;

    public VitalReading(String id, String timestamp, int systolicBP, int diastolicBP,
                        int bloodSugar, int spo2, double temperatureF, int heartRate, ChannelType source) {
        this.id = id;
        this.timestamp = timestamp;
        this.systolicBP = systolicBP;
        this.diastolicBP = diastolicBP;
        this.bloodSugar = bloodSugar;
        this.spo2 = spo2;
        this.temperatureF = temperatureF;
        this.heartRate = heartRate;
        this.source = source != null ? source : ChannelType.APP;
    }

    public String getId() { return id; }
    public String getTimestamp() { return timestamp; }
    public int getSystolicBP() { return systolicBP; }
    public int getDiastolicBP() { return diastolicBP; }
    public int getBloodSugar() { return bloodSugar; }
    public int getSpo2() { return spo2; }
    public double getTemperatureF() { return temperatureF; }
    public int getHeartRate() { return heartRate; }
    public ChannelType getSource() { return source; }

    @Override
    public String toString() {
        return String.format("BP %d/%d mmHg | Sugar %d mg/dL | SpO2 %d%% | Temp %.1f°F | HR %d bpm [%s]",
                systolicBP, diastolicBP, bloodSugar, spo2, temperatureF, heartRate, source.getCode());
    }
}
