package com.medibridge.model.users;

import com.medibridge.model.clinical.*;
import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;
import com.medibridge.model.enums.RiskLevel;
import com.medibridge.model.enums.UserRole;

import java.util.ArrayList;
import java.util.List;

/**
 * Patient entity extending PortalUser.
 * Encapsulates clinical history, medications, check-ins, records, and recovery roadmap.
 */
public class Patient extends PortalUser {
    private int age;
    private String gender;
    private String villageOrCity;
    private boolean rural;
    private ChannelType preferredChannel;
    private String assignedDoctorId;
    private String assignedChwId;
    private String diagnosis;
    private final List<String> chronicConditions;
    private String doctorNotes;
    private boolean critical;
    private RiskLevel riskLevel;
    private String lastUpdatedAt;

    private final List<VitalReading> vitalsHistory;
    private final List<MedicationItem> medications;
    private final List<CheckInEntry> checkIns;
    private final List<MedicalRecord> records;
    private final List<RecoveryMilestone> recoveryRoadmap;

    private String aiClinicalSummary;
    private String aiClinicalFlag; // worsening, stable, improving

    public Patient(String id, String name, int age, String gender, String villageOrCity, boolean rural,
                   ChannelType preferredChannel, String phone, String email, String password,
                   String assignedDoctorId, String assignedChwId, String diagnosis,
                   List<String> chronicConditions, String doctorNotes, boolean critical,
                   RiskLevel riskLevel, String lastUpdatedAt,
                   List<VitalReading> vitalsHistory, List<MedicationItem> medications,
                   List<CheckInEntry> checkIns, List<MedicalRecord> records,
                   List<RecoveryMilestone> recoveryRoadmap) {
        super(id, name, phone, "", Language.EN,
                preferredChannel == ChannelType.SMS ? ChannelType.SMS : ChannelType.WHATSAPP,
                true, email, password);
        this.age = age;
        this.gender = gender;
        this.villageOrCity = villageOrCity;
        this.rural = rural;
        this.preferredChannel = preferredChannel != null ? preferredChannel : ChannelType.APP;
        this.assignedDoctorId = assignedDoctorId;
        this.assignedChwId = assignedChwId;
        this.diagnosis = diagnosis;
        this.chronicConditions = new ArrayList<>(chronicConditions != null ? chronicConditions : List.of());
        this.doctorNotes = doctorNotes != null ? doctorNotes : "";
        this.critical = critical;
        this.riskLevel = riskLevel != null ? riskLevel : RiskLevel.STABLE;
        this.lastUpdatedAt = lastUpdatedAt;
        this.vitalsHistory = new ArrayList<>(vitalsHistory != null ? vitalsHistory : List.of());
        this.medications = new ArrayList<>(medications != null ? medications : List.of());
        this.checkIns = new ArrayList<>(checkIns != null ? checkIns : List.of());
        this.records = new ArrayList<>(records != null ? records : List.of());
        this.recoveryRoadmap = new ArrayList<>(recoveryRoadmap != null ? recoveryRoadmap : List.of());
    }

    @Override
    public UserRole getRole() {
        return UserRole.PATIENT;
    }

    public boolean authenticateByOtp(String rawPhone, String otpCode) {
        if (otpCode == null || !otpCode.trim().equals("1234")) return false;
        String inputPhone = normalizeLast10Digits(rawPhone);
        return inputPhone.length() == 10 && normalizeLast10Digits(getPhone()).equals(inputPhone);
    }

    public VitalReading getLatestVitals() {
        if (vitalsHistory.isEmpty()) return null;
        return vitalsHistory.get(vitalsHistory.size() - 1);
    }

    public int getTotalMissedConsecutiveDoses() {
        int sum = 0;
        for (MedicationItem m : medications) {
            sum += m.getMissedConsecutive();
        }
        return sum;
    }

    public int getRecoveryProgressPercent() {
        if (recoveryRoadmap.isEmpty()) return 0;
        long done = recoveryRoadmap.stream().filter(RecoveryMilestone::isCompleted).count();
        return (int) Math.round((done * 100.0) / recoveryRoadmap.size());
    }

    public void escalateToCritical(String timestampIso) {
        this.critical = true;
        this.riskLevel = RiskLevel.CRITICAL;
        this.lastUpdatedAt = timestampIso;
    }

    public void addVitalReading(VitalReading vital) {
        this.vitalsHistory.add(vital);
    }

    public void addCheckInAtFront(CheckInEntry checkIn) {
        this.checkIns.add(0, checkIn);
    }

    public void addMedicationAtFront(MedicationItem med) {
        this.medications.add(0, med);
    }

    public void addRecordAtFront(MedicalRecord record) {
        this.records.add(0, record);
    }

    public void replaceRecoveryRoadmap(List<RecoveryMilestone> milestones) {
        this.recoveryRoadmap.clear();
        this.recoveryRoadmap.addAll(milestones);
    }

    public int getAge() { return age; }
    public String getGender() { return gender; }
    public String getVillageOrCity() { return villageOrCity; }
    public boolean isRural() { return rural; }
    public ChannelType getPreferredChannel() { return preferredChannel; }
    public void setPreferredChannel(ChannelType preferredChannel) { this.preferredChannel = preferredChannel; }
    public String getAssignedDoctorId() { return assignedDoctorId; }
    public String getAssignedChwId() { return assignedChwId; }
    public String getDiagnosis() { return diagnosis; }
    public List<String> getChronicConditions() { return chronicConditions; }
    public String getDoctorNotes() { return doctorNotes; }
    public void setDoctorNotes(String doctorNotes) { this.doctorNotes = doctorNotes; }
    public boolean isCritical() { return critical; }
    public void setCritical(boolean critical) { this.critical = critical; }
    public RiskLevel getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }
    public String getLastUpdatedAt() { return lastUpdatedAt; }
    public void setLastUpdatedAt(String lastUpdatedAt) { this.lastUpdatedAt = lastUpdatedAt; }
    public List<VitalReading> getVitalsHistory() { return vitalsHistory; }
    public List<MedicationItem> getMedications() { return medications; }
    public List<CheckInEntry> getCheckIns() { return checkIns; }
    public List<MedicalRecord> getRecords() { return records; }
    public List<RecoveryMilestone> getRecoveryRoadmap() { return recoveryRoadmap; }
    public String getAiClinicalSummary() { return aiClinicalSummary; }
    public void setAiClinicalSummary(String aiClinicalSummary) { this.aiClinicalSummary = aiClinicalSummary; }
    public String getAiClinicalFlag() { return aiClinicalFlag; }
    public void setAiClinicalFlag(String aiClinicalFlag) { this.aiClinicalFlag = aiClinicalFlag; }

    @Override
    public String getSummaryLine() {
        return String.format("%s (%d, %s) — %s [%s]",
                getName(), age, villageOrCity, diagnosis, riskLevel.getCode().toUpperCase());
    }
}
