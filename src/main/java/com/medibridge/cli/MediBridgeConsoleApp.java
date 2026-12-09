package com.medibridge.cli;

import com.medibridge.model.clinical.*;
import com.medibridge.model.donor.*;
import com.medibridge.model.enums.*;
import com.medibridge.model.health.EvaluatedHealthParam;
import com.medibridge.model.health.SimpleExplanation;
import com.medibridge.model.messaging.AlertLogEntry;
import com.medibridge.model.messaging.UserMessagingProfile;
import com.medibridge.model.users.Doctor;
import com.medibridge.model.users.Patient;
import com.medibridge.service.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Interactive Java OOP Console Interface for MediBridge.
 * Allows demonstrating every feature directly in Java terminal without Node/Browser.
 */
public class MediBridgeConsoleApp {
    private final MediBridgeContext ctx;
    private final Scanner scanner;
    private Language currentLanguage = Language.EN;

    public MediBridgeConsoleApp(MediBridgeContext ctx) {
        this.ctx = ctx;
        this.scanner = new Scanner(System.in);
    }

    public void run() {
        println("============================================================");
        println("   MediBridge (Java OOP Edition) — Care Continuity Platform ");
        println("   AI Configured: " + (ctx.getAiService().isConfigured() ? "YES (Gemini Live)" : "Offline Fallback Mode"));
        println("============================================================");

        while (true) {
            println("\n[Main Menu] Language: " + currentLanguage.getNativeLabel());
            println("1. Doctor Portal Login");
            println("2. Patient Portal Login");
            println("3. Emergency Blood & Organ Donor Hub");
            println("4. Switch Language (EN / HI / KN / TA / TE)");
            println("0. Exit");
            String choice = prompt("Select option");

            switch (choice) {
                case "1" -> handleDoctorLogin();
                case "2" -> handlePatientLogin();
                case "3" -> runDonorHubMenu();
                case "4" -> switchLanguage();
                case "0" -> {
                    println("Goodbye! Stay healthy.");
                    return;
                }
                default -> println("Invalid selection.");
            }
        }
    }

    private void switchLanguage() {
        println("1. English (en) | 2. हिन्दी (hi) | 3. ಕನ್ನಡ (kn) | 4. தமிழ் (ta) | 5. తెలుగు (te)");
        String c = prompt("Choose language");
        currentLanguage = switch (c) {
            case "2" -> Language.HI;
            case "3" -> Language.KN;
            case "4" -> Language.TA;
            case "5" -> Language.TE;
            default -> Language.EN;
        };
        println("Language switched to: " + currentLanguage.getNativeLabel());
    }

    private void handleDoctorLogin() {
        println("\nDemo Doctor: priya.nair@medibridge.org / demo-doctor-123");
        String id = prompt("Doctor email or phone");
        String pw = prompt("Password");
        Optional<Doctor> doc = ctx.getAuthService().loginDoctor(ctx.getState(), id, pw);
        if (doc.isEmpty()) {
            println("Invalid doctor credentials.");
            return;
        }
        runDoctorMenu(doc.get());
    }

    private void runDoctorMenu(Doctor doctor) {
        while (true) {
            println("\n--- Doctor Portal: " + doctor.getSummaryLine() + " ---");
            println("1. View Priority & Critical Patients");
            println("2. View & Acknowledge Escalation Alerts");
            println("3. AI Clinical Patient Summary");
            println("4. Order Medicines / Lab Tests / Equipment");
            println("5. Advance Supply Order Status");
            println("6. Send WhatsApp/SMS Alert to Patient");
            println("7. View Today's Appointments");
            println("0. Sign Out");

            String c = prompt("Doctor action");
            switch (c) {
                case "1" -> {
                    for (Patient p : ctx.getState().getPatients()) {
                        VitalReading v = p.getLatestVitals();
                        println(String.format("  [%s] %s | Vitals: %s",
                                p.getId(), p.getSummaryLine(), v != null ? v.toString() : "None"));
                    }
                }
                case "2" -> {
                    List<EscalationAlert> alerts = ctx.getState().getEscalations();
                    for (EscalationAlert a : alerts) {
                        println(String.format("  [%s] (%s) %s — %s [Ack: %s]",
                                a.getId(), a.getSeverity(), a.getPatientName(), a.getReason(), a.isAcknowledged()));
                    }
                    String ackId = prompt("Enter escalation ID to acknowledge (or blank to skip)");
                    if (!ackId.isBlank()) {
                        boolean ok = ctx.getClinicalService().acknowledgeEscalation(ctx.getState(), ackId);
                        println(ok ? "Escalation acknowledged." : "Not found.");
                    }
                }
                case "3" -> {
                    String pid = prompt("Patient ID (e.g., pat-1)");
                    ctx.getState().findPatientById(pid).ifPresentOrElse(p -> {
                        AiService.PatientSummaryResult sum = ctx.getAiService().summarisePatient(p, currentLanguage);
                        println("Trend: " + sum.trendFlag());
                        println("Summary: " + sum.summary());
                        println("Risks: " + String.join("; ", sum.keyRisks()));
                        println("Next Actions: " + String.join("; ", sum.nextActions()));
                    }, () -> println("Patient not found."));
                }
                case "4" -> {
                    String pid = prompt("Patient ID (e.g., pat-1)");
                    String type = prompt("Item type (medicine / lab_test / equipment)");
                    String name = prompt("Item name");
                    String inst = prompt("Instructions");
                    SupplyOrder ord = ctx.getClinicalService().createSupplyOrder(
                            ctx.getState(), pid, doctor.getId(), OrderItemType.fromCode(type), name, inst, null);
                    println("Created Order " + ord.getId() + " [" + ord.getStatus().getLabel() + "]");
                }
                case "5" -> {
                    for (SupplyOrder o : ctx.getState().getOrders()) {
                        println("  " + o.getId() + ": " + o.getItemName() + " -> " + o.getStatus().getLabel());
                    }
                    String oid = prompt("Order ID to advance");
                    ctx.getClinicalService().advanceSupplyOrderStatus(ctx.getState(), oid)
                            .ifPresentOrElse(o -> println("Updated status: " + o.getStatus().getLabel()),
                                    () -> println("Order not found."));
                }
                case "6" -> {
                    String pid = prompt("Patient ID (e.g., pat-1)");
                    UserMessagingProfile prof = ctx.getAddonState().getProfiles().get(pid);
                    if (prof == null) {
                        println("Messaging profile not found.");
                        break;
                    }
                    String msg = prompt("Message text");
                    MessagingService.SendAlertResult res = ctx.getMessagingService().sendAlert(
                            ctx.getAddonState(),
                            new MessagingService.SendAlertRequest(
                                    prof, prof.getPreferredChannel(), currentLanguage,
                                    AlertTemplateId.MANUAL_DOCTOR_NOTE,
                                    Map.of("patient_name", prof.getName(), "doctor_name", doctor.getName(), "value", msg),
                                    null, false, null, null, doctor.getId(), doctor.getName(), false, null, true
                            ));
                    if (res.sentOrLogged()) {
                        println("Alert logged (" + res.logs().get(0).getStatus().getLabel() + ").");
                        if (res.whatsappUrl() != null) println("WhatsApp link: " + res.whatsappUrl());
                    } else {
                        println("Alert blocked: " + res.blockedReason());
                    }
                }
                case "7" -> {
                    for (Appointment a : ctx.getState().getAppointments()) {
                        if (a.getDoctorId().equals(doctor.getId())) {
                            println(String.format("  [%s] %s %s | Patient %s | %s (%s)",
                                    a.getId(), a.getDate(), a.getSlot(), a.getPatientId(), a.getReason(), a.getStatus().getCode()));
                        }
                    }
                }
                case "0" -> { return; }
                default -> println("Invalid option.");
            }
        }
    }

    private void handlePatientLogin() {
        println("\nDemo Patient: ramesh.gowda@patient.in / demo-patient-123 (or OTP phone 9900122334, OTP 1234)");
        String mode = prompt("Login mode: 1=Password, 2=OTP");
        Optional<Patient> pat;
        if ("2".equals(mode)) {
            String phone = prompt("Phone");
            String otp = prompt("Enter OTP (1234)");
            pat = ctx.getAuthService().loginPatientByOtp(ctx.getState(), phone, otp);
        } else {
            String id = prompt("Email or phone");
            String pw = prompt("Password");
            pat = ctx.getAuthService().loginPatientByPassword(ctx.getState(), id, pw);
        }
        if (pat.isEmpty()) {
            println("Invalid patient credentials.");
            return;
        }
        runPatientMenu(pat.get());
    }

    private void runPatientMenu(Patient patient) {
        while (true) {
            println("\n--- Patient Portal: " + patient.getSummaryLine() + " ---");
            println("Recovery Roadmap Progress: " + patient.getRecoveryProgressPercent() + "%");
            println("1. Simple View for Health Numbers (" + currentLanguage.getNativeLabel() + ")");
            println("2. Submit Daily Check-In (auto-escalates if thresholds crossed)");
            println("3. Mark Medication Dose (Taken / Missed)");
            println("4. Decode Prescription Note");
            println("5. Trigger Emergency SOS");
            println("6. Book / Reschedule / Cancel Appointment");
            println("7. View Alert & Message Log");
            println("0. Sign Out");

            String c = prompt("Patient action");
            switch (c) {
                case "1" -> {
                    List<EvaluatedHealthParam> params = ctx.getHealthEvaluator().extractPatientParameters(
                            patient, ctx.getAddonState().getCustomRanges().get(patient.getId()));
                    for (EvaluatedHealthParam ep : params) {
                        SimpleExplanation exp = ctx.getAiService().explainHealthParameter(ep, currentLanguage);
                        println(String.format("  [%s] %s: %s (%s)",
                                ep.getStatus().name(), ep.getMedicalName(), ep.getDisplayValue(), ep.getStatus().getLabel()));
                        println("      -> " + exp.getOneLiner());
                    }
                }
                case "2" -> {
                    int sbp = Integer.parseInt(prompt("Systolic BP (e.g., 125 or 185)"));
                    int dbp = Integer.parseInt(prompt("Diastolic BP (e.g., 80 or 112)"));
                    int sugar = Integer.parseInt(prompt("Blood Sugar mg/dL (e.g., 130 or 295)"));
                    double temp = Double.parseDouble(prompt("Temperature °F (e.g., 98.4)"));
                    String sym = prompt("Symptoms");
                    ClinicalDecisionService.ActionOutcome res = ctx.getClinicalService().applyDailyCheckIn(
                            ctx.getState(), patient.getId(), sym, temp, sbp, dbp, sugar, null, "fair", ChannelType.APP, null);
                    println(res.message() + (res.escalated() ? " -> Reasons: " + String.join(", ", res.reasons()) : ""));
                }
                case "3" -> {
                    for (MedicationItem m : patient.getMedications()) {
                        println(String.format("  [%s] %s %s (%s) — Taken: %s, MissedStreak: %d, Streak: %d",
                                m.getId(), m.getName(), m.getDose(), m.getTimingDetail(),
                                m.isTakenToday(), m.getMissedConsecutive(), m.getStreakDays()));
                    }
                    String medId = prompt("Medication ID");
                    boolean taken = "t".equalsIgnoreCase(prompt("Action: (t)aken or (m)issed"));
                    ClinicalDecisionService.ActionOutcome res = ctx.getClinicalService().markMedicationDose(
                            ctx.getState(), patient.getId(), medId, taken, null);
                    println(res.message() + (res.escalated() ? " -> ESCALATED: " + String.join(", ", res.reasons()) : ""));
                }
                case "4" -> {
                    String note = prompt("Paste prescription note");
                    AiService.DecodedPrescriptionResult dec = ctx.getAiService().decodePrescription(note, null, null, currentLanguage);
                    println("Explanation: " + dec.plainExplanation());
                    for (AiService.DecodedMedicine m : dec.medicines()) {
                        println("  * " + m.name() + " " + m.dose() + " (" + m.timing() + " - " + m.timingDetail() + ", " + m.durationDays() + "d)");
                    }
                }
                case "5" -> {
                    String note = prompt("Emergency note (optional)");
                    EscalationAlert sos = ctx.getClinicalService().triggerPatientSOS(ctx.getState(), patient.getId(), note, null);
                    println("SOS Triggered! Alert ID: " + sos.getId() + " | Patient now CRITICAL.");
                }
                case "6" -> {
                    String act = prompt("1=Book, 2=Cancel");
                    if ("2".equals(act)) {
                        String aid = prompt("Appointment ID");
                        println(ctx.getClinicalService().cancelAppointment(ctx.getState(), aid) ? "Cancelled." : "Not found.");
                    } else {
                        String date = prompt("Date YYYY-MM-DD");
                        String slot = prompt("Slot (e.g., 11:00 AM)");
                        String reason = prompt("Reason");
                        Appointment a = ctx.getClinicalService().bookAppointment(
                                ctx.getState(), patient.getId(), patient.getAssignedDoctorId(), date, slot, reason, "video");
                        println("Booked appointment: " + a.getId());
                    }
                }
                case "7" -> {
                    for (AlertLogEntry l : ctx.getAddonState().getAlertLogs()) {
                        if (l.getRecipientId().equals(patient.getId())) {
                            println("  [" + l.getEffectiveChannel().getCode() + "] " + l.getMessageBody() + " (" + l.getStatus().getLabel() + ")");
                        }
                    }
                }
                case "0" -> { return; }
                default -> println("Invalid option.");
            }
        }
    }

    private void runDonorHubMenu() {
        while (true) {
            println("\n--- Emergency Blood & Organ Donor Hub ---");
            println("1. View Active Blood Requests & Rank Matching Donors");
            println("2. Register Blood Donor & Check Eligibility");
            println("3. Register Organ Donor Pledge");
            println("0. Back");
            String c = prompt("Donor Hub choice");
            switch (c) {
                case "1" -> {
                    for (BloodRequest r : ctx.getDonorState().getRequests()) {
                        println(String.format("  [%s] %s needs %s (%d units) @ %s, %s [%s]",
                                r.getId(), r.getPatientName(), r.getBloodGroupNeeded().getLabel(),
                                r.getUnitsNeeded(), r.getHospitalName(), r.getCity(), r.getStatus().getLabel()));
                        List<RankedDonorMatch> matches = ctx.getDonorService().rankMatchingDonors(
                                r, ctx.getDonorState().getDonors(), ctx.getDonationRules(), LocalDate.now(ZoneOffset.UTC));
                        for (int i = 0; i < Math.min(3, matches.size()); i++) {
                            RankedDonorMatch m = matches.get(i);
                            println(String.format("      #%d %s (%s) ~%dkm | %s | Score %d",
                                    i + 1, m.getDonor().getFirstName(), m.getDonor().getBloodGroup().getLabel(),
                                    m.getApproximateDistanceKm(), m.getEligibility().getStatus().getCode(), m.getScore()));
                        }
                    }
                }
                case "2" -> {
                    String name = prompt("Full name");
                    int age = Integer.parseInt(prompt("Age"));
                    String sex = prompt("Sex (male/female/other)");
                    double weight = Double.parseDouble(prompt("Weight kg"));
                    BloodGroup bg = BloodGroup.fromLabel(prompt("Blood group (e.g., O+, A-, B+)"));
                    String city = prompt("City");
                    String pin = prompt("6-digit PIN");
                    String lastDate = prompt("Last donation YYYY-MM-DD (or blank)");
                    EligibilityResult res = ctx.getDonorService().evaluateDonorEligibility(
                            age, sex, weight, lastDate, EligibilityQuestions.allEligible(),
                            ctx.getDonationRules(), LocalDate.now(ZoneOffset.UTC));
                    println("Eligibility: " + res.getStatus().getCode());
                    res.getReasons().forEach(r -> println("  - " + r));
                    BloodDonor donor = new BloodDonor("edon-" + UUID.randomUUID().toString().substring(0, 6),
                            name, age, sex, weight, bg, city, city, pin, "9000012345", true,
                            currentLanguage, ChannelType.WHATSAPP, lastDate, true, false, 15,
                            EligibilityQuestions.allEligible(), true, true, Instant.now().toString());
                    ctx.getDonorState().getDonors().add(0, donor);
                    println("Donor registered with ID: " + donor.getId());
                }
                case "3" -> {
                    String name = prompt("Full name");
                    int age = Integer.parseInt(prompt("Age"));
                    String city = prompt("City");
                    String mobile = prompt("10-digit mobile");
                    String kinName = prompt("Next of kin name");
                    String kinRel = prompt("Next of kin relationship");
                    String kinMob = prompt("Next of kin mobile");
                    List<String> errs = ctx.getDonorService().validateOrganPledge(
                            name, age, city, mobile, true, List.of("kidneys", "corneas"),
                            kinName, kinRel, kinMob, true, true, name, "");
                    if (!errs.isEmpty()) {
                        errs.forEach(e -> println("Error: " + e));
                    } else {
                        String code = ctx.getDonorService().generatePledgeCode(ctx.getDonorState().getOrganPledges().size(), Instant.now());
                        OrganPledge pledge = new OrganPledge(
                                "pledge-" + UUID.randomUUID().toString().substring(0, 6),
                                code, name, age, "other", BloodGroup.O_POS, city, mobile, "",
                                currentLanguage, "after_death", true, List.of("kidneys", "corneas"),
                                List.of(), "", kinName, kinRel, kinMob, true, true, name,
                                LocalDate.now().toString(), "active", Instant.now().toString(), Instant.now().toString());
                        ctx.getDonorState().getOrganPledges().add(0, pledge);
                        println("Organ Pledge Registered! Code: " + code);
                    }
                }
                case "0" -> { return; }
                default -> println("Invalid option.");
            }
        }
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        return scanner.nextLine().trim();
    }

    private void println(String msg) {
        System.out.println(msg);
    }
}
