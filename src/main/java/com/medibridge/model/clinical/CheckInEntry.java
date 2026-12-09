package com.medibridge.model.clinical;

import com.medibridge.model.enums.ChannelType;

public class CheckInEntry {
    private final String id;
    private final String patientId;
    private final String timestamp;
    private final String symptoms;
    private final double temperatureF;
    private final int systolicBP;
    private final int diastolicBP;
    private final int bloodSugar;
    private final String mood; // good, fair, unwell
    private final ChannelType channel;
    private final boolean flagged;

    public CheckInEntry(String id, String patientId, String timestamp, String symptoms,
                        double temperatureF, int systolicBP, int diastolicBP, int bloodSugar,
                        String mood, ChannelType channel, boolean flagged) {
        this.id = id;
        this.patientId = patientId;
        this.timestamp = timestamp;
        this.symptoms = symptoms;
        this.temperatureF = temperatureF;
        this.systolicBP = systolicBP;
        this.diastolicBP = diastolicBP;
        this.bloodSugar = bloodSugar;
        this.mood = mood != null ? mood : "fair";
        this.channel = channel != null ? channel : ChannelType.APP;
        this.flagged = flagged;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getTimestamp() { return timestamp; }
    public String getSymptoms() { return symptoms; }
    public double getTemperatureF() { return temperatureF; }
    public int getSystolicBP() { return systolicBP; }
    public int getDiastolicBP() { return diastolicBP; }
    public int getBloodSugar() { return bloodSugar; }
    public String getMood() { return mood; }
    public ChannelType getChannel() { return channel; }
    public boolean isFlagged() { return flagged; }
}
