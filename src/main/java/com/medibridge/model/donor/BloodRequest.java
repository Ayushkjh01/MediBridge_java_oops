package com.medibridge.model.donor;

import com.medibridge.model.enums.BloodGroup;
import com.medibridge.model.enums.RequestStatus;
import com.medibridge.model.enums.RequestUrgency;

import java.util.ArrayList;
import java.util.List;

public class BloodRequest {
    private final String id;
    private final String patientName;
    private final BloodGroup bloodGroupNeeded;
    private final String component; // whole_blood, platelets, plasma
    private final int unitsNeeded;
    private final RequestUrgency urgency;
    private final String hospitalName;
    private final String city;
    private final String pinCode;
    private final String requesterName;
    private final String requesterMobile;
    private final String relationship;
    private final String note;
    private final String hospitalOrDoctorRef;
    private final boolean hospitalVerified;
    private final boolean genuineConfirmed;
    private RequestStatus status;
    private final String createdAt;
    private final String expiresAt;
    private final List<String> notifiedDonorIds = new ArrayList<>();
    private final List<DonorResponse> confirmedResponses = new ArrayList<>();
    private String completedAt;

    public BloodRequest(String id, String patientName, BloodGroup bloodGroupNeeded, String component,
                        int unitsNeeded, RequestUrgency urgency, String hospitalName, String city,
                        String pinCode, String requesterName, String requesterMobile, String relationship,
                        String note, String hospitalOrDoctorRef, boolean hospitalVerified,
                        boolean genuineConfirmed, RequestStatus status, String createdAt, String expiresAt) {
        this.id = id;
        this.patientName = patientName;
        this.bloodGroupNeeded = bloodGroupNeeded;
        this.component = component != null ? component : "whole_blood";
        this.unitsNeeded = unitsNeeded;
        this.urgency = urgency != null ? urgency : RequestUrgency.URGENT;
        this.hospitalName = hospitalName;
        this.city = city;
        this.pinCode = pinCode;
        this.requesterName = requesterName;
        this.requesterMobile = requesterMobile;
        this.relationship = relationship;
        this.note = note != null ? note : "";
        this.hospitalOrDoctorRef = hospitalOrDoctorRef;
        this.hospitalVerified = hospitalVerified;
        this.genuineConfirmed = genuineConfirmed;
        this.status = status != null ? status : RequestStatus.OPEN;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public String getId() { return id; }
    public String getPatientName() { return patientName; }
    public BloodGroup getBloodGroupNeeded() { return bloodGroupNeeded; }
    public String getComponent() { return component; }
    public int getUnitsNeeded() { return unitsNeeded; }
    public RequestUrgency getUrgency() { return urgency; }
    public String getHospitalName() { return hospitalName; }
    public String getCity() { return city; }
    public String getPinCode() { return pinCode; }
    public String getRequesterName() { return requesterName; }
    public String getRequesterMobile() { return requesterMobile; }
    public String getRelationship() { return relationship; }
    public String getNote() { return note; }
    public String getHospitalOrDoctorRef() { return hospitalOrDoctorRef; }
    public boolean isHospitalVerified() { return hospitalVerified; }
    public boolean isGenuineConfirmed() { return genuineConfirmed; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public String getCreatedAt() { return createdAt; }
    public String getExpiresAt() { return expiresAt; }
    public List<String> getNotifiedDonorIds() { return notifiedDonorIds; }
    public List<DonorResponse> getConfirmedResponses() { return confirmedResponses; }
    public String getCompletedAt() { return completedAt; }
    public void setCompletedAt(String completedAt) { this.completedAt = completedAt; }
}
