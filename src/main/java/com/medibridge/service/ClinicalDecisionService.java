package com.medibridge.service;

import com.medibridge.model.clinical.*;
import com.medibridge.model.enums.*;
import com.medibridge.model.users.Patient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Core clinical decision-support and care-continuity engine.
 * Translates all rules from clinicalLogic.ts into Java OOP services.
 */
public class ClinicalDecisionService {

    public record ThresholdEvaluation(boolean crossed, List<String> reasons) {}

    public record ActionOutcome(boolean escalated, List<String> reasons, String message) {}

    public ThresholdEvaluation evaluateVitalThresholds(int systolicBP, int diastolicBP,
                                                            int bloodSugar, Integer spo2,
                                                            double temperatureF) {
        List<String> reasons = new ArrayList<>();

        if (systolicBP >= 175 || diastolicBP >= 110) {
            reasons.add(String.format("High BP (%d/%d mmHg)", systolicBP, diastolicBP));
        } else if (systolicBP <= 85) {
            reasons.add(String.format("Low Systolic BP (%d mmHg)", systolicBP));
        }

        if (bloodSugar >= 280) {
            reasons.add(String.format("High Blood Sugar (%d mg/dL)", bloodSugar));
        } else if (bloodSugar > 0 && bloodSugar <= 65) {
            reasons.add(String.format("Low Blood Sugar (%d mg/dL)", bloodSugar));
        }

        if (spo2 != null && spo2 > 0 && spo2 <= 91) {
            reasons.add(String.format("Low SpO2 (%d%%)", spo2));
        }

        if (temperatureF >= 102.0) {
            reasons.add(String.format(Locale.US, "High Fever (%.1f°F)", temperatureF));
        }

        return new ThresholdEvaluation(!reasons.isEmpty(), reasons);
    }

    public ThresholdEvaluation evaluateMedicationEscalation(List<MedicationItem> medications) {
        List<String> reasons = new ArrayList<>();
        for (MedicationItem m : medications) {
            if (m.getMissedConsecutive() >= 2) {
                reasons.add(String.format("Missed %d consecutive doses of %s (%s)",
                        m.getMissedConsecutive(), m.getName(), m.getDose()));
            }
        }
        return new ThresholdEvaluation(!reasons.isEmpty(), reasons);
    }

    public ActionOutcome applyDailyCheckIn(MediBridgeState state, String patientId, String symptoms,
                                             double temperatureF, int systolicBP, int diastolicBP,
                                             int bloodSugar, Integer spo2, String mood,
                                             ChannelType channel, String nowIso) {
        Optional<Patient> opt = state.findPatientById(patientId);
        if (opt.isEmpty()) {
            return new ActionOutcome(false, List.of(), "Patient not found");
        }
        Patient patient = opt.get();
        String ts = nowIso != null ? nowIso : Instant.now().toString();
        ThresholdEvaluation threshold = evaluateVitalThresholds(systolicBP, diastolicBP, bloodSugar, spo2, temperatureF);

        VitalReading latest = patient.getLatestVitals();
        int effectiveSpo2 = spo2 != null ? spo2 : (latest != null ? latest.getSpo2() : 97);
        int effectiveHr = latest != null ? latest.getHeartRate() : 78;
        ChannelType effectiveChannel = channel != null ? channel : ChannelType.APP;

        VitalReading newVital = new VitalReading(
                "vital-" + shortId(), ts, systolicBP, diastolicBP, bloodSugar,
                effectiveSpo2, temperatureF, effectiveHr, effectiveChannel);

        String cleanSymptoms = (symptoms != null && !symptoms.isBlank()) ? symptoms.trim() : "Routine daily check-in";
        CheckInEntry newCheckIn = new CheckInEntry(
                "ci-" + shortId(), patientId, ts, cleanSymptoms,
                temperatureF, systolicBP, diastolicBP, bloodSugar,
                mood, effectiveChannel, threshold.crossed());

        patient.addVitalReading(newVital);
        patient.addCheckInAtFront(newCheckIn);
        patient.setLastUpdatedAt(ts);

        if (threshold.crossed()) {
            patient.escalateToCritical(ts);
            state.getEscalations().add(0, new EscalationAlert(
                    "esc-" + shortId(),
                    patient.getId(),
                    patient.getName(),
                    "Threshold crossed: " + String.join(", ", threshold.reasons()),
                    "critical",
                    ts,
                    false
            ));
        }

        return new ActionOutcome(threshold.crossed(), threshold.reasons(),
                threshold.crossed() ? "Escalated to critical care" : "Check-in recorded");
    }

    public ActionOutcome markMedicationDose(MediBridgeState state, String patientId, String medId,
                                              boolean taken, String nowIso) {
        Optional<Patient> opt = state.findPatientById(patientId);
        if (opt.isEmpty()) {
            return new ActionOutcome(false, List.of(), "Patient not found");
        }
        Patient patient = opt.get();
        String ts = nowIso != null ? nowIso : Instant.now().toString();

        boolean found = false;
        for (MedicationItem med : patient.getMedications()) {
            if (med.getId().equals(medId)) {
                if (taken) {
                    med.markTaken();
                } else {
                    med.markMissed();
                }
                found = true;
                break;
            }
        }
        if (!found) {
            return new ActionOutcome(false, List.of(), "Medication not found");
        }

        patient.setLastUpdatedAt(ts);
        ThresholdEvaluation medEval = evaluateMedicationEscalation(patient.getMedications());

        if (medEval.crossed()) {
            patient.escalateToCritical(ts);
            state.getEscalations().add(0, new EscalationAlert(
                    "esc-" + shortId(),
                    patient.getId(),
                    patient.getName(),
                    String.join("; ", medEval.reasons()),
                    "critical",
                    ts,
                    false
            ));
        }

        return new ActionOutcome(medEval.crossed(), medEval.reasons(),
                taken ? "Dose marked taken" : "Dose marked missed");
    }

    public EscalationAlert triggerPatientSOS(MediBridgeState state, String patientId, String note, String nowIso) {
        Optional<Patient> opt = state.findPatientById(patientId);
        if (opt.isEmpty()) return null;

        Patient patient = opt.get();
        String ts = nowIso != null ? nowIso : Instant.now().toString();
        String reason = (note != null && !note.isBlank())
                ? "Emergency SOS triggered by patient: " + note.trim()
                : "Emergency SOS triggered by patient — immediate physician callback requested";

        patient.escalateToCritical(ts);
        EscalationAlert alert = new EscalationAlert(
                "sos-" + shortId(), patient.getId(), patient.getName(), reason, "sos", ts, false);
        state.getEscalations().add(0, alert);
        return alert;
    }

    public boolean acknowledgeEscalation(MediBridgeState state, String escalationId) {
        Optional<EscalationAlert> opt = state.findEscalationById(escalationId);
        opt.ifPresent(EscalationAlert::acknowledge);
        return opt.isPresent();
    }

    public Appointment bookAppointment(MediBridgeState state, String patientId, String doctorId,
                                       String date, String slot, String reason, String channel) {
        String cleanReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Follow-up consultation";
        Appointment appt = new Appointment(
                "appt-" + shortId(), patientId, doctorId, date, slot, cleanReason,
                AppointmentStatus.SCHEDULED, channel != null ? channel : "video");
        state.getAppointments().add(0, appt);
        return appt;
    }

    public boolean rescheduleAppointment(MediBridgeState state, String appointmentId, String newDate, String newSlot) {
        Optional<Appointment> opt = state.findAppointmentById(appointmentId);
        opt.ifPresent(a -> a.reschedule(newDate, newSlot));
        return opt.isPresent();
    }

    public boolean cancelAppointment(MediBridgeState state, String appointmentId) {
        Optional<Appointment> opt = state.findAppointmentById(appointmentId);
        opt.ifPresent(Appointment::cancel);
        return opt.isPresent();
    }

    public SupplyOrder createSupplyOrder(MediBridgeState state, String patientId, String doctorId,
                                         OrderItemType itemType, String itemName, String instructions, String nowIso) {
        String ts = nowIso != null ? nowIso : Instant.now().toString();
        SupplyOrder order = new SupplyOrder(
                "ord-" + shortId(), patientId, doctorId, itemType,
                itemName.trim(), instructions.trim(), OrderStatus.REQUESTED, ts);
        state.getOrders().add(0, order);
        return order;
    }

    public Optional<SupplyOrder> advanceSupplyOrderStatus(MediBridgeState state, String orderId) {
        Optional<SupplyOrder> opt = state.findOrderById(orderId);
        opt.ifPresent(SupplyOrder::advanceStatus);
        return opt;
    }

    public List<MedicationItem> addMedicationsFromDecoded(MediBridgeState state, String patientId,
                                                          List<MedicationItem> newMeds) {
        Optional<Patient> opt = state.findPatientById(patientId);
        if (opt.isEmpty()) return List.of();
        Patient p = opt.get();
        for (int i = newMeds.size() - 1; i >= 0; i--) {
            p.addMedicationAtFront(newMeds.get(i));
        }
        return newMeds;
    }

    public MedicalRecord addMedicalRecord(MediBridgeState state, String patientId, String title,
                                          String category, String date, String summary,
                                          boolean sharedWithDoctor, String fileName) {
        Optional<Patient> opt = state.findPatientById(patientId);
        if (opt.isEmpty()) return null;
        MedicalRecord rec = new MedicalRecord(
                "rec-" + shortId(), patientId, title, category, date, summary, sharedWithDoctor, fileName);
        opt.get().addRecordAtFront(rec);
        return rec;
    }

    public boolean toggleRecordShare(MediBridgeState state, String patientId, String recordId) {
        Optional<Patient> opt = state.findPatientById(patientId);
        if (opt.isEmpty()) return false;
        for (MedicalRecord r : opt.get().getRecords()) {
            if (r.getId().equals(recordId)) {
                r.toggleShareWithDoctor();
                return true;
            }
        }
        return false;
    }

    public boolean toggleRoadmapMilestone(MediBridgeState state, String patientId, String milestoneId) {
        Optional<Patient> opt = state.findPatientById(patientId);
        if (opt.isEmpty()) return false;
        for (RecoveryMilestone m : opt.get().getRecoveryRoadmap()) {
            if (m.getId().equals(milestoneId)) {
                m.toggleCompleted();
                return true;
            }
        }
        return false;
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
