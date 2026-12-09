package com.medibridge.model.clinical;

public class MedicalRecord {
    private final String id;
    private final String patientId;
    private final String title;
    private final String category; // reports, prescriptions, scans
    private final String date;
    private final String summary;
    private boolean sharedWithDoctor;
    private final String fileName;

    public MedicalRecord(String id, String patientId, String title, String category,
                         String date, String summary, boolean sharedWithDoctor, String fileName) {
        this.id = id;
        this.patientId = patientId;
        this.title = title;
        this.category = category;
        this.date = date;
        this.summary = summary;
        this.sharedWithDoctor = sharedWithDoctor;
        this.fileName = fileName;
    }

    public void toggleShareWithDoctor() {
        this.sharedWithDoctor = !this.sharedWithDoctor;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
    public String getSummary() { return summary; }
    public boolean isSharedWithDoctor() { return sharedWithDoctor; }
    public void setSharedWithDoctor(boolean sharedWithDoctor) { this.sharedWithDoctor = sharedWithDoctor; }
    public String getFileName() { return fileName; }
}
