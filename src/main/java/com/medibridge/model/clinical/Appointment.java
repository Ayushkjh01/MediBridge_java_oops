package com.medibridge.model.clinical;

import com.medibridge.model.enums.AppointmentStatus;

public class Appointment {
    private final String id;
    private final String patientId;
    private final String doctorId;
    private String date;
    private String slot;
    private String reason;
    private AppointmentStatus status;
    private final String channel; // video, clinic, chw_assisted

    public Appointment(String id, String patientId, String doctorId, String date, String slot,
                       String reason, AppointmentStatus status, String channel) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.slot = slot;
        this.reason = reason;
        this.status = status != null ? status : AppointmentStatus.SCHEDULED;
        this.channel = channel != null ? channel : "video";
    }

    public void reschedule(String newDate, String newSlot) {
        this.date = newDate;
        this.slot = newSlot;
        this.status = AppointmentStatus.SCHEDULED;
    }

    public void cancel() {
        this.status = AppointmentStatus.CANCELLED;
    }

    public void complete() {
        this.status = AppointmentStatus.COMPLETED;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getDate() { return date; }
    public String getSlot() { return slot; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public AppointmentStatus getStatus() { return status; }
    public String getChannel() { return channel; }
}
