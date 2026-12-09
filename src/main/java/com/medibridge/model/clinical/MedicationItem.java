package com.medibridge.model.clinical;

import com.medibridge.model.enums.MedTiming;

public class MedicationItem {
    private final String id;
    private String name;
    private String dose;
    private MedTiming timing;
    private String timingDetail;
    private int durationDays;
    private boolean takenToday;
    private boolean missedToday;
    private int missedConsecutive;
    private int streakDays;

    public MedicationItem(String id, String name, String dose, MedTiming timing, String timingDetail,
                          int durationDays, boolean takenToday, boolean missedToday,
                          int missedConsecutive, int streakDays) {
        this.id = id;
        this.name = name;
        this.dose = dose;
        this.timing = timing;
        this.timingDetail = timingDetail;
        this.durationDays = durationDays > 0 ? durationDays : 7;
        this.takenToday = takenToday;
        this.missedToday = missedToday;
        this.missedConsecutive = missedConsecutive;
        this.streakDays = streakDays;
    }

    public void markTaken() {
        if (!this.takenToday) {
            this.streakDays++;
        }
        this.takenToday = true;
        this.missedToday = false;
        this.missedConsecutive = 0;
    }

    public void markMissed() {
        this.takenToday = false;
        this.missedToday = true;
        this.missedConsecutive++;
        this.streakDays = 0;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }
    public MedTiming getTiming() { return timing; }
    public void setTiming(MedTiming timing) { this.timing = timing; }
    public String getTimingDetail() { return timingDetail; }
    public void setTimingDetail(String timingDetail) { this.timingDetail = timingDetail; }
    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }
    public boolean isTakenToday() { return takenToday; }
    public boolean isMissedToday() { return missedToday; }
    public int getMissedConsecutive() { return missedConsecutive; }
    public int getStreakDays() { return streakDays; }
}
