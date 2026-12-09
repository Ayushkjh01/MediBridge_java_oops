package com.medibridge.repository;

import com.medibridge.model.clinical.*;
import com.medibridge.model.donor.*;
import com.medibridge.model.enums.AlertTemplateId;
import com.medibridge.model.enums.HealthParamKey;
import com.medibridge.model.health.EvaluatedHealthParam;
import com.medibridge.model.health.PatientRangeOverride;
import com.medibridge.model.messaging.AlertLogEntry;
import com.medibridge.model.messaging.AddonStoreState;
import com.medibridge.model.messaging.MessagingSettings;
import com.medibridge.model.messaging.UserMessagingProfile;
import com.medibridge.model.users.Doctor;
import com.medibridge.model.users.Patient;
import com.medibridge.model.users.VillageHealthWorker;

import java.util.*;

/**
 * Serializes MediBridge OOP domain objects into JSON-ready Maps & Lists.
 */
public final class StateSerializer {
    private StateSerializer() {}

    public static Map<String, Object> serializeState(MediBridgeState state) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("doctors", state.getDoctors().stream().map(StateSerializer::serializeDoctor).toList());
        root.put("villageHealthWorker", serializeChw(state.getVillageHealthWorker()));
        root.put("patients", state.getPatients().stream().map(StateSerializer::serializePatient).toList());
        root.put("appointments", state.getAppointments().stream().map(StateSerializer::serializeAppointment).toList());
        root.put("orders", state.getOrders().stream().map(StateSerializer::serializeOrder).toList());
        root.put("escalations", state.getEscalations().stream().map(StateSerializer::serializeEscalation).toList());
        return root;
    }

    public static Map<String, Object> serializeDoctor(Doctor d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("name", d.getName());
        m.put("specialty", d.getSpecialty());
        m.put("hospital", d.getHospital());
        m.put("experienceYears", d.getExperienceYears());
        m.put("languages", d.getLanguages());
        m.put("email", d.getEmail());
        m.put("phone", d.getPhone());
        m.put("photoUrl", d.getPhotoUrl());
        m.put("availableSlots", d.getAvailableSlots());
        m.put("preferredLanguage", d.getPreferredLanguage().getCode());
        m.put("alertChannel", d.getAlertChannel().getCode());
        m.put("alertConsent", d.isAlertConsent());
        return m;
    }

    public static Map<String, Object> serializeChw(VillageHealthWorker chw) {
        if (chw == null) return Map.of();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", chw.getId());
        m.put("name", chw.getName());
        m.put("roleTitle", chw.getRoleTitle());
        m.put("villageCluster", chw.getVillageCluster());
        m.put("phone", chw.getPhone());
        m.put("photoUrl", chw.getPhotoUrl());
        m.put("assignedPatientIds", chw.getAssignedPatientIds());
        return m;
    }

    public static Map<String, Object> serializePatient(Patient p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("age", p.getAge());
        m.put("gender", p.getGender());
        m.put("villageOrCity", p.getVillageOrCity());
        m.put("isRural", p.isRural());
        m.put("preferredChannel", p.getPreferredChannel().getCode());
        m.put("phone", p.getPhone());
        m.put("email", p.getEmail());
        m.put("assignedDoctorId", p.getAssignedDoctorId());
        m.put("assignedChwId", p.getAssignedChwId());
        m.put("diagnosis", p.getDiagnosis());
        m.put("chronicConditions", p.getChronicConditions());
        m.put("doctorNotes", p.getDoctorNotes());
        m.put("isCritical", p.isCritical());
        m.put("riskLevel", p.getRiskLevel().getCode());
        m.put("lastUpdatedAt", p.getLastUpdatedAt());
        m.put("vitalsHistory", serializeVitalsList(p.getVitalsHistory()));
        m.put("medications", serializeMedicationsList(p.getMedications()));
        m.put("checkIns", serializeCheckInsList(p.getCheckIns()));
        m.put("records", serializeRecordsList(p.getRecords()));
        m.put("recoveryRoadmap", serializeRoadmapList(p.getRecoveryRoadmap()));
        m.put("recoveryProgressPercent", p.getRecoveryProgressPercent());
        m.put("preferredLanguage", p.getPreferredLanguage().getCode());
        m.put("alertChannel", p.getAlertChannel().getCode());
        m.put("alertConsent", p.isAlertConsent());
        if (p.getAiClinicalSummary() != null) m.put("aiClinicalSummary", p.getAiClinicalSummary());
        if (p.getAiClinicalFlag() != null) m.put("aiClinicalFlag", p.getAiClinicalFlag());
        return m;
    }

    public static List<Map<String, Object>> serializeVitalsList(List<VitalReading> vitals) {
        return vitals.stream().map(v -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.getId());
            m.put("timestamp", v.getTimestamp());
            m.put("systolicBP", v.getSystolicBP());
            m.put("diastolicBP", v.getDiastolicBP());
            m.put("bloodSugar", v.getBloodSugar());
            m.put("spo2", v.getSpo2());
            m.put("temperatureF", v.getTemperatureF());
            m.put("heartRate", v.getHeartRate());
            m.put("source", v.getSource().getCode());
            return m;
        }).toList();
    }

    public static List<Map<String, Object>> serializeMedicationsList(List<MedicationItem> meds) {
        return meds.stream().map(med -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", med.getId());
            m.put("name", med.getName());
            m.put("dose", med.getDose());
            m.put("timing", med.getTiming().getCode());
            m.put("timingDetail", med.getTimingDetail());
            m.put("durationDays", med.getDurationDays());
            m.put("takenToday", med.isTakenToday());
            m.put("missedToday", med.isMissedToday());
            m.put("missedConsecutive", med.getMissedConsecutive());
            m.put("streakDays", med.getStreakDays());
            return m;
        }).toList();
    }

    public static List<Map<String, Object>> serializeCheckInsList(List<CheckInEntry> entries) {
        return entries.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("patientId", c.getPatientId());
            m.put("timestamp", c.getTimestamp());
            m.put("symptoms", c.getSymptoms());
            m.put("temperatureF", c.getTemperatureF());
            m.put("systolicBP", c.getSystolicBP());
            m.put("diastolicBP", c.getDiastolicBP());
            m.put("bloodSugar", c.getBloodSugar());
            m.put("mood", c.getMood());
            m.put("channel", c.getChannel().getCode());
            m.put("flagged", c.isFlagged());
            return m;
        }).toList();
    }

    public static List<Map<String, Object>> serializeRecordsList(List<MedicalRecord> recs) {
        return recs.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("patientId", r.getPatientId());
            m.put("title", r.getTitle());
            m.put("category", r.getCategory());
            m.put("date", r.getDate());
            m.put("summary", r.getSummary());
            m.put("sharedWithDoctor", r.isSharedWithDoctor());
            if (r.getFileName() != null) m.put("fileName", r.getFileName());
            return m;
        }).toList();
    }

    public static List<Map<String, Object>> serializeRoadmapList(List<RecoveryMilestone> steps) {
        return steps.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("title", s.getTitle());
            m.put("timeframe", s.getTimeframe());
            m.put("description", s.getDescription());
            m.put("completed", s.isCompleted());
            return m;
        }).toList();
    }

    public static Map<String, Object> serializeAppointment(Appointment a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("patientId", a.getPatientId());
        m.put("doctorId", a.getDoctorId());
        m.put("date", a.getDate());
        m.put("slot", a.getSlot());
        m.put("reason", a.getReason());
        m.put("status", a.getStatus().getCode());
        m.put("channel", a.getChannel());
        return m;
    }

    public static Map<String, Object> serializeOrder(SupplyOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("patientId", o.getPatientId());
        m.put("doctorId", o.getDoctorId());
        m.put("itemType", o.getItemType().getCode());
        m.put("itemName", o.getItemName());
        m.put("instructions", o.getInstructions());
        m.put("status", o.getStatus().getLabel());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }

    public static Map<String, Object> serializeEscalation(EscalationAlert e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("patientId", e.getPatientId());
        m.put("patientName", e.getPatientName());
        m.put("reason", e.getReason());
        m.put("severity", e.getSeverity());
        m.put("timestamp", e.getTimestamp());
        m.put("acknowledged", e.isAcknowledged());
        return m;
    }

    public static Map<String, Object> serializeEvaluatedParam(EvaluatedHealthParam p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", p.getKey().getKey());
        m.put("medicalName", p.getMedicalName());
        m.put("displayValue", p.getDisplayValue());
        m.put("numericValue", p.getNumericValue());
        m.put("unit", p.getUnit());
        m.put("status", p.getStatus().getCode());
        m.put("statusLabel", p.getStatus().getLabel());
        m.put("plainNormalRange", p.getRange().getPlainNormalRange());
        m.put("markerPercent", p.getMarkerPercent());
        m.put("sourceLabel", p.getSourceLabel());
        m.put("recordedAt", p.getRecordedAt());
        return m;
    }

    public static Map<String, Object> serializeAlertLog(AlertLogEntry l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("timestamp", l.getTimestamp());
        m.put("recipientId", l.getRecipientId());
        m.put("recipientName", l.getRecipientName());
        m.put("recipientPhone", l.getRecipientPhone());
        m.put("recipientRole", l.getRecipientRole().getCode());
        m.put("channel", l.getChannel().getCode());
        m.put("effectiveChannel", l.getEffectiveChannel().getCode());
        m.put("language", l.getLanguage().getCode());
        m.put("templateId", l.getTemplateId().getCode());
        m.put("messageBody", l.getMessageBody());
        m.put("status", l.getStatus().getLabel());
        m.put("mode", l.getMode().getCode());
        m.put("isCritical", l.isCritical());
        m.put("acknowledged", l.isAcknowledged());
        if (l.getErrorReason() != null) m.put("errorReason", l.getErrorReason());
        return m;
    }

    public static Map<String, Object> serializeDonorState(EmergencyDonorState ds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("donors", ds.getDonors().stream().map(StateSerializer::serializeDonor).toList());
        m.put("requests", ds.getRequests().stream().map(StateSerializer::serializeBloodRequest).toList());
        m.put("organPledges", ds.getOrganPledges().stream().map(StateSerializer::serializeOrganPledge).toList());
        return m;
    }

    public static Map<String, Object> serializeDonor(BloodDonor d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("firstName", d.getFirstName());
        m.put("age", d.getAge());
        m.put("sex", d.getSex());
        m.put("bloodGroup", d.getBloodGroup().getLabel());
        m.put("city", d.getCity());
        m.put("area", d.getArea());
        m.put("pinCode", d.getPinCode());
        m.put("availableNow", d.isAvailableNow());
        m.put("alertsPaused", d.isAlertsPaused());
        m.put("preferredLanguage", d.getPreferredLanguage().getCode());
        m.put("preferredChannel", d.getPreferredChannel().getCode());
        return m;
    }

    public static Map<String, Object> serializeBloodRequest(BloodRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("patientName", r.getPatientName());
        m.put("bloodGroupNeeded", r.getBloodGroupNeeded().getLabel());
        m.put("component", r.getComponent());
        m.put("unitsNeeded", r.getUnitsNeeded());
        m.put("urgency", r.getUrgency().getCode());
        m.put("hospitalName", r.getHospitalName());
        m.put("city", r.getCity());
        m.put("pinCode", r.getPinCode());
        m.put("status", r.getStatus().getLabel());
        m.put("createdAt", r.getCreatedAt());
        m.put("expiresAt", r.getExpiresAt());
        m.put("hospitalVerified", r.isHospitalVerified());
        m.put("requesterName", r.getRequesterName());
        m.put("note", r.getNote());
        m.put("confirmedResponses", r.getConfirmedResponses().stream().map(resp -> {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("id", resp.getId());
            rm.put("donorId", resp.getDonorId());
            rm.put("donorFirstName", resp.getDonorFirstName());
            rm.put("donorBloodGroup", resp.getDonorBloodGroup().getLabel());
            rm.put("donorArea", resp.getDonorArea());
            rm.put("donorMobile", resp.isContactRevealed() ? resp.getDonorMobile() : "Hidden until confirmed");
            rm.put("approximateDistanceKm", resp.getApproximateDistanceKm());
            rm.put("confirmedTime", resp.getConfirmedTime());
            rm.put("confirmedPlace", resp.getConfirmedPlace());
            rm.put("respondedAt", resp.getRespondedAt());
            return rm;
        }).toList());
        return m;
    }

    public static Map<String, Object> serializeAddonState(AddonStoreState addon) {
        Map<String, Object> root = new LinkedHashMap<>();
        Map<String, Object> profiles = new LinkedHashMap<>();
        for (Map.Entry<String, UserMessagingProfile> e : addon.getProfiles().entrySet()) {
            UserMessagingProfile p = e.getValue();
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("userId", p.getUserId());
            pm.put("role", p.getRole().getCode());
            pm.put("name", p.getName());
            pm.put("countryCode", p.getCountryCode());
            pm.put("phoneNumber", p.getPhoneNumber());
            pm.put("preferredLanguage", p.getPreferredLanguage().getCode());
            pm.put("preferredChannel", p.getPreferredChannel().getCode());
            pm.put("consentGiven", p.isConsentGiven());
            profiles.put(e.getKey(), pm);
        }
        root.put("profiles", profiles);

        MessagingSettings s = addon.getSettings();
        Map<String, Object> sm = new LinkedHashMap<>();
        sm.put("mode", s.getMode().getCode());
        sm.put("providerEndpointFlag", s.isProviderEndpointFlag());
        sm.put("fallbackToSms", s.isFallbackToSms());
        sm.put("quietHoursEnabled", s.isQuietHoursEnabled());
        sm.put("quietStartHour", s.getQuietStartHour());
        sm.put("quietEndHour", s.getQuietEndHour());
        Map<String, Object> rules = new LinkedHashMap<>();
        for (Map.Entry<AlertTemplateId, Boolean> re : s.getRuleToggles().entrySet()) {
            rules.put(re.getKey().getCode(), re.getValue());
        }
        sm.put("rules", rules);
        root.put("settings", sm);

        root.put("alertLogs", addon.getAlertLogs().stream().map(StateSerializer::serializeAlertLog).toList());

        Map<String, Object> cr = new LinkedHashMap<>();
        for (Map.Entry<String, Map<HealthParamKey, PatientRangeOverride>> pe : addon.getCustomRanges().entrySet()) {
            Map<String, Object> pm = new LinkedHashMap<>();
            for (Map.Entry<HealthParamKey, PatientRangeOverride> ke : pe.getValue().entrySet()) {
                PatientRangeOverride ov = ke.getValue();
                Map<String, Object> om = new LinkedHashMap<>();
                om.put("normalMin", ov.getNormalMin());
                om.put("normalMax", ov.getNormalMax());
                if (ov.getAmberLowMin() != null) om.put("amberLowMin", ov.getAmberLowMin());
                om.put("amberHighMax", ov.getAmberHighMax());
                pm.put(ke.getKey().getKey(), om);
            }
            cr.put(pe.getKey(), pm);
        }
        root.put("customRanges", cr);
        return root;
    }

    public static Map<String, Object> serializeOrganPledge(OrganPledge p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("pledgeCode", p.getPledgeCode());
        m.put("fullName", p.getFullName());
        m.put("bloodGroup", p.getBloodGroup().getLabel());
        m.put("city", p.getCity());
        m.put("pledgeType", p.getPledgeType());
        m.put("allSuitableOrgans", p.isAllSuitableOrgans());
        m.put("organs", p.getOrgans());
        m.put("status", p.getStatus());
        m.put("signedDate", p.getSignedDate());
        return m;
    }
}
