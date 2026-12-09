package com.medibridge.repository;

import com.medibridge.model.clinical.*;
import com.medibridge.model.donor.*;
import com.medibridge.model.enums.*;
import com.medibridge.model.messaging.AddonStoreState;
import com.medibridge.model.messaging.AlertLogEntry;
import com.medibridge.model.messaging.UserMessagingProfile;
import com.medibridge.model.users.Doctor;
import com.medibridge.model.users.Patient;
import com.medibridge.model.users.VillageHealthWorker;
import com.medibridge.service.MessageTemplateEngine;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Populates the exact MediBridge demo dataset (2 Doctors, 1 ASHA/CHW, 8 Patients,
 * Appointments, Supply Orders, Escalations, Alert Logs, and Emergency Blood/Organ Donors).
 */
public final class SeedDataFactory {
    private SeedDataFactory() {}

    private static String hoursAgo(long h) {
        return Instant.now().minus(h, ChronoUnit.HOURS).toString();
    }

    private static String hoursFromNow(long h) {
        return Instant.now().plus(h, ChronoUnit.HOURS).toString();
    }

    private static String daysAgo(long d) {
        return Instant.now().minus(d, ChronoUnit.DAYS).toString();
    }

    private static String offsetDate(int days) {
        return LocalDate.now().plusDays(days).toString();
    }

    public static MediBridgeState createInitialMediBridgeState() {
        String today = offsetDate(0);
        String tomorrow = offsetDate(1);
        String dayAfter = offsetDate(2);

        List<Doctor> doctors = List.of(
                new Doctor("doc-1", "Dr. Priya Nair", "Internal Medicine & Chronic Care",
                        "Sparsh District & Tele-Care Hospital", 11,
                        List.of("English", "Kannada", "Hindi"),
                        "priya.nair@medibridge.org", "+91 98450 11223", "demo-doctor-123",
                        "/assets/images/doctor_ananya_rao_1796461964659.jpg",
                        List.of("09:30 AM", "11:00 AM", "02:30 PM", "04:00 PM", "05:30 PM")),
                new Doctor("doc-2", "Dr. Rohan Sharma", "Cardiology & Critical Care",
                        "Sparsh District & Tele-Care Hospital", 14,
                        List.of("English", "Hindi"),
                        "rohan.sharma@medibridge.org", "+91 98201 44556", "demo-doctor-123",
                        "/assets/images/doctor_vikram_kulkarni_1796461965214.jpg",
                        List.of("10:00 AM", "12:00 PM", "03:00 PM", "04:30 PM"))
        );

        VillageHealthWorker chw = new VillageHealthWorker(
                "chw-1", "Sunita Devi", "Village Health Coordinator (ASHA)",
                "Kanakapura & Ramanagara Cluster (12 Villages)", "+91 97412 88990",
                "/assets/images/worker_sunita_devi_1796461964833.jpg",
                List.of("pat-1", "pat-2", "pat-4", "pat-6", "pat-7"));

        Patient pat1 = new Patient(
                "pat-1", "Ramesh Gowda", 68, "Male", "Harohalli Village", true, ChannelType.WHATSAPP,
                "+91 99001 22334", "ramesh.gowda@patient.in", "demo-patient-123",
                "doc-1", "chw-1", "Uncontrolled Type 2 Diabetes & Hypertension",
                List.of("Type 2 Diabetes", "Hypertension"),
                "Monitor fasting sugar daily. Avoid salty pickles. Take Metformin after breakfast and Amlodipine in the morning.",
                true, RiskLevel.CRITICAL, hoursAgo(2),
                List.of(
                        new VitalReading("v-101", daysAgo(5), 148, 92, 210, 97, 98.4, 82, ChannelType.CHW),
                        new VitalReading("v-102", daysAgo(4), 154, 95, 228, 96, 98.6, 84, ChannelType.WHATSAPP),
                        new VitalReading("v-103", daysAgo(3), 162, 98, 245, 96, 98.5, 86, ChannelType.WHATSAPP),
                        new VitalReading("v-104", daysAgo(2), 168, 102, 264, 95, 98.8, 88, ChannelType.CHW),
                        new VitalReading("v-105", daysAgo(1), 174, 106, 276, 95, 98.7, 91, ChannelType.WHATSAPP),
                        new VitalReading("v-106", hoursAgo(2), 184, 112, 302, 94, 98.9, 94, ChannelType.WHATSAPP)
                ),
                List.of(
                        new MedicationItem("m-101", "Metformin SR", "500 mg", MedTiming.MORNING, "After breakfast", 30, true, false, 0, 9),
                        new MedicationItem("m-102", "Amlodipine", "5 mg", MedTiming.MORNING, "Before 9:00 AM", 30, false, true, 1, 0),
                        new MedicationItem("m-103", "Glimepiride", "1 mg", MedTiming.NIGHT, "Before dinner", 30, false, false, 0, 6)
                ),
                List.of(
                        new CheckInEntry("ci-101", "pat-1", hoursAgo(2), "Mild dizziness since morning, blurred vision briefly", 98.9, 184, 112, 302, "unwell", ChannelType.WHATSAPP, true),
                        new CheckInEntry("ci-102", "pat-1", daysAgo(1), "Feeling tired after evening walk", 98.7, 174, 106, 276, "fair", ChannelType.WHATSAPP, false)
                ),
                List.of(
                        new MedicalRecord("rec-101", "pat-1", "HbA1c & Fasting Lipid Panel", "reports", offsetDate(-6), "HbA1c 8.9%, Fasting Glucose 242 mg/dL, LDL 132 mg/dL.", true, "hba1c_ramesh_dec.pdf"),
                        new MedicalRecord("rec-102", "pat-1", "Sparsh Tele-Clinic Prescription", "prescriptions", offsetDate(-10), "Metformin SR 500mg OD, Amlodipine 5mg OD, Glimepiride 1mg HS.", true, "rx_ramesh_nov.jpg")
                ),
                List.of(
                        new RecoveryMilestone("rm-101", "Stabilize Morning Blood Pressure", "Week 1", "Log morning BP daily via app or WhatsApp with Sunita Devi.", true),
                        new RecoveryMilestone("rm-102", "Zero Missed Antihypertensive Doses", "Week 2", "Maintain 7-day adherence streak on Amlodipine 5mg.", false),
                        new RecoveryMilestone("rm-103", "Fasting Sugar Below 160 mg/dL", "Week 3-4", "Follow low-glycemic millet diet and 20-min evening walk.", false),
                        new RecoveryMilestone("rm-104", "Repeat HbA1c Lab Review", "Week 8", "Complete follow-up blood draw at Harohalli PHC.", false)
                )
        );

        Patient pat2 = new Patient(
                "pat-2", "Lakshmiamma", 72, "Female", "Maralawadi Village", true, ChannelType.SMS,
                "+91 98451 66778", "lakshmi.devi@patient.in", "demo-patient-123",
                "doc-2", "chw-1", "Congestive Heart Failure (NYHA Class II) & COPD",
                List.of("Heart Failure", "COPD"),
                "Restrict fluid intake to 1.5L/day. Weigh every morning. Use Budesonide inhaler twice daily. Notify immediately if SpO2 drops below 92%.",
                true, RiskLevel.CRITICAL, hoursAgo(2),
                List.of(
                        new VitalReading("v-201", daysAgo(4), 124, 78, 112, 94, 98.4, 88, ChannelType.CHW),
                        new VitalReading("v-202", daysAgo(3), 128, 80, 118, 93, 98.6, 90, ChannelType.SMS),
                        new VitalReading("v-203", daysAgo(2), 130, 82, 115, 92, 99.1, 94, ChannelType.CHW),
                        new VitalReading("v-204", hoursAgo(2), 136, 86, 120, 90, 99.4, 98, ChannelType.CHW)
                ),
                List.of(
                        new MedicationItem("m-201", "Furosemide", "40 mg", MedTiming.MORNING, "8:00 AM", 30, true, false, 0, 12),
                        new MedicationItem("m-202", "Budesonide Inhaler", "200 mcg", MedTiming.EVENING, "2 puffs evening", 30, false, false, 0, 10)
                ),
                List.of(
                        new CheckInEntry("ci-201", "pat-2", hoursAgo(2), "Shortness of breath while climbing two steps; ankle swelling", 99.4, 136, 86, 120, "unwell", ChannelType.SMS, true)
                ),
                List.of(
                        new MedicalRecord("rec-201", "pat-2", "2D Echocardiogram Summary", "scans", offsetDate(-12), "LVEF 42%, mild mitral regurgitation, no pericardial effusion.", true, null)
                ),
                List.of(
                        new RecoveryMilestone("rm-201", "Daily Oxygen & Weight Monitoring", "Week 1", "Check pulse oximeter reading morning and evening.", true),
                        new RecoveryMilestone("rm-202", "Reduce Ankle Edema", "Week 2", "Strict salt restriction and daily diuretic compliance.", false),
                        new RecoveryMilestone("rm-203", "Cardiology Video Review", "Week 3", "Joint video check-in with Dr. Rohan Sharma and Sunita.", false)
                )
        );

        Patient pat3 = new Patient(
                "pat-3", "Aravind Kulkarni", 54, "Male", "Kanakapura Town", false, ChannelType.APP,
                "+91 98802 33445", "aravind.k@patient.in", "demo-patient-123",
                "doc-1", null, "Type 2 Diabetes Mellitus (Moderate Control)",
                List.of("Type 2 Diabetes"),
                "Post-prandial sugars slightly elevated. Continue evening walk and adhere to Metformin + Sitagliptin.",
                false, RiskLevel.MODERATE, hoursAgo(5),
                List.of(
                        new VitalReading("v-301", daysAgo(5), 132, 84, 168, 98, 98.4, 76, ChannelType.APP),
                        new VitalReading("v-302", daysAgo(3), 128, 82, 158, 98, 98.3, 74, ChannelType.APP),
                        new VitalReading("v-303", daysAgo(1), 130, 84, 174, 98, 98.5, 75, ChannelType.APP),
                        new VitalReading("v-304", hoursAgo(5), 126, 80, 152, 99, 98.4, 72, ChannelType.APP)
                ),
                List.of(
                        new MedicationItem("m-301", "Metformin + Sitagliptin", "500/50 mg", MedTiming.MORNING, "After breakfast", 60, true, false, 0, 14),
                        new MedicationItem("m-302", "Atorvastatin", "10 mg", MedTiming.NIGHT, "At bedtime", 60, false, false, 0, 14)
                ),
                List.of(
                        new CheckInEntry("ci-301", "pat-3", hoursAgo(5), "No chest pain or dizziness; walked 25 minutes", 98.4, 126, 80, 152, "good", ChannelType.APP, false)
                ),
                List.of(
                        new MedicalRecord("rec-301", "pat-3", "Quarterly Blood Sugar Chart", "reports", offsetDate(-4), "Fasting avg 134 mg/dL, PP avg 168 mg/dL.", true, null)
                ),
                List.of(
                        new RecoveryMilestone("rm-301", "Consistent Morning Readings", "Week 1-2", "Log fasting glucose 4 days a week.", true),
                        new RecoveryMilestone("rm-302", "30-Minute Daily Brisk Walk", "Week 3-4", "Maintain steady aerobic activity.", true),
                        new RecoveryMilestone("rm-303", "Ophthalmology Retinal Screening", "Week 6", "Annual diabetic eye check at district clinic.", false)
                )
        );

        Patient pat4 = new Patient(
                "pat-4", "Meena Kumari", 46, "Female", "Sathanur Village", true, ChannelType.WHATSAPP,
                "+91 97390 11882", "meena.kumari@patient.in", "demo-patient-123",
                "doc-1", "chw-1", "Persistent Bronchial Asthma & Hypertension",
                List.of("Asthma", "Hypertension"),
                "Avoid wood-smoke exposure while cooking. Keep Salbutamol rescue inhaler accessible.",
                false, RiskLevel.MODERATE, hoursAgo(6),
                List.of(
                        new VitalReading("v-401", daysAgo(5), 144, 90, 108, 95, 98.6, 84, ChannelType.WHATSAPP),
                        new VitalReading("v-402", daysAgo(3), 148, 92, 112, 94, 98.7, 86, ChannelType.CHW),
                        new VitalReading("v-403", hoursAgo(6), 142, 88, 110, 96, 98.5, 80, ChannelType.WHATSAPP)
                ),
                List.of(
                        new MedicationItem("m-401", "Telmisartan", "40 mg", MedTiming.MORNING, "8:00 AM", 30, false, true, 1, 0),
                        new MedicationItem("m-402", "Formoterol + Budesonide", "6/200 mcg", MedTiming.NIGHT, "Before sleep", 30, true, false, 0, 5)
                ),
                List.of(
                        new CheckInEntry("ci-401", "pat-4", hoursAgo(6), "Mild evening wheezing, settled after inhaler", 98.5, 142, 88, 110, "fair", ChannelType.WHATSAPP, false)
                ),
                List.of(
                        new MedicalRecord("rec-401", "pat-4", "Chest X-Ray PA View", "scans", offsetDate(-15), "No consolidation or pleural effusion; hyperinflated lung fields.", true, null)
                ),
                List.of(
                        new RecoveryMilestone("rm-401", "Trigger Reduction Plan", "Week 1", "Use clean stove ventilation and dust mask.", true),
                        new RecoveryMilestone("rm-402", "Inhaler Spacer Technique", "Week 2", "Verify spacer use with Sunita Devi.", false),
                        new RecoveryMilestone("rm-403", "BP Under 135/85 mmHg", "Week 4", "Daily Telmisartan adherence.", false)
                )
        );

        Patient pat5 = new Patient(
                "pat-5", "Suresh Shetty", 61, "Male", "Ramanagara", false, ChannelType.APP,
                "+91 99455 77112", "suresh.shetty@patient.in", "demo-patient-123",
                "doc-2", null, "Post-PTCA Coronary Artery Disease & Hypertension",
                List.of("Coronary Artery Disease", "Hypertension"),
                "Strict dual antiplatelet therapy (Aspirin + Clopidogrel). Do not miss any dose.",
                false, RiskLevel.STABLE, hoursAgo(4),
                List.of(
                        new VitalReading("v-501", daysAgo(6), 134, 84, 118, 98, 98.4, 72, ChannelType.APP),
                        new VitalReading("v-502", daysAgo(4), 128, 80, 114, 98, 98.4, 70, ChannelType.APP),
                        new VitalReading("v-503", daysAgo(2), 124, 78, 110, 99, 98.3, 68, ChannelType.APP),
                        new VitalReading("v-504", hoursAgo(4), 122, 78, 109, 99, 98.4, 69, ChannelType.APP)
                ),
                List.of(
                        new MedicationItem("m-501", "Aspirin + Clopidogrel", "75/75 mg", MedTiming.AFTERNOON, "After lunch", 90, true, false, 0, 21),
                        new MedicationItem("m-502", "Metoprolol Succinate", "25 mg", MedTiming.MORNING, "8:00 AM", 90, true, false, 0, 21)
                ),
                List.of(
                        new CheckInEntry("ci-501", "pat-5", hoursAgo(4), "Comfortable, zero chest tightness on morning walk", 98.4, 122, 78, 109, "good", ChannelType.APP, false)
                ),
                List.of(
                        new MedicalRecord("rec-501", "pat-5", "Post-Stent Discharge Summary", "reports", offsetDate(-22), "LAD DES placed successfully. Continue DAPT for 12 months.", true, null)
                ),
                List.of(
                        new RecoveryMilestone("rm-501", "Wound & Access Site Healing", "Week 1", "Keep radial puncture site clean and dry.", true),
                        new RecoveryMilestone("rm-502", "15-Minute Graded Walking", "Week 2-3", "Walk on flat ground without exertion.", true),
                        new RecoveryMilestone("rm-503", "Lipid & ECG Follow-Up", "Week 6", "Check LDL target < 70 mg/dL.", false)
                )
        );

        Patient pat6 = new Patient(
                "pat-6", "Basavaraju N", 59, "Male", "Channapatna Rural", true, ChannelType.SMS,
                "+91 96112 55443", "basavaraju@patient.in", "demo-patient-123",
                "doc-1", "chw-1", "Type 2 Diabetes with Diabetic Neuropathy",
                List.of("Type 2 Diabetes"),
                "Check feet every night for sores or numbness. Take Pregabalin at bedtime.",
                false, RiskLevel.MODERATE, hoursAgo(9),
                List.of(
                        new VitalReading("v-601", daysAgo(5), 136, 86, 198, 97, 98.5, 78, ChannelType.SMS),
                        new VitalReading("v-602", daysAgo(2), 138, 88, 192, 97, 98.4, 77, ChannelType.CHW),
                        new VitalReading("v-603", hoursAgo(9), 134, 84, 186, 98, 98.5, 76, ChannelType.SMS)
                ),
                List.of(
                        new MedicationItem("m-601", "Metformin", "850 mg", MedTiming.MORNING, "After breakfast", 30, true, false, 0, 4),
                        new MedicationItem("m-602", "Pregabalin + Methylcobalamin", "75 mg", MedTiming.NIGHT, "At bedtime", 30, false, false, 1, 0)
                ),
                List.of(
                        new CheckInEntry("ci-601", "pat-6", hoursAgo(9), "Mild tingling in soles of feet at night", 98.5, 134, 84, 186, "fair", ChannelType.SMS, false)
                ),
                List.of(),
                List.of(
                        new RecoveryMilestone("rm-601", "Daily Foot Inspection", "Daily", "Check for cuts or blisters using a mirror.", true),
                        new RecoveryMilestone("rm-602", "Blood Sugar Stabilization", "Week 2-4", "Keep fasting glucose under 140 mg/dL.", false)
                )
        );

        Patient pat7 = new Patient(
                "pat-7", "Kavitha Bai", 39, "Female", "Kodihalli Village", true, ChannelType.WHATSAPP,
                "+91 98448 90901", "kavitha.bai@patient.in", "demo-patient-123",
                "doc-1", "chw-1", "Hypothyroidism & Iron-Deficiency Anemia",
                List.of("Hypothyroidism"),
                "Take Thyroxine empty stomach 30 min before tea. Iron tablet after lunch with lemon water, never with milk.",
                false, RiskLevel.STABLE, hoursAgo(12),
                List.of(
                        new VitalReading("v-701", daysAgo(6), 114, 74, 96, 98, 98.4, 74, ChannelType.CHW),
                        new VitalReading("v-702", hoursAgo(12), 116, 76, 98, 99, 98.3, 72, ChannelType.WHATSAPP)
                ),
                List.of(
                        new MedicationItem("m-701", "Levothyroxine", "50 mcg", MedTiming.MORNING, "Empty stomach", 90, true, false, 0, 18),
                        new MedicationItem("m-702", "Ferrous Ascorbate", "100 mg", MedTiming.AFTERNOON, "After lunch", 60, true, false, 0, 11)
                ),
                List.of(
                        new CheckInEntry("ci-701", "pat-7", hoursAgo(12), "Energy levels improved this week", 98.3, 116, 76, 98, "good", ChannelType.WHATSAPP, false)
                ),
                List.of(
                        new MedicalRecord("rec-701", "pat-7", "TSH & Complete Blood Count", "reports", offsetDate(-9), "TSH 5.2 mIU/L, Hemoglobin 9.8 g/dL.", true, null)
                ),
                List.of(
                        new RecoveryMilestone("rm-701", "Early Morning Thyroid Dose", "Week 1-4", "Consistent empty-stomach timing before tea.", true),
                        new RecoveryMilestone("rm-702", "Hemoglobin Above 11.5 g/dL", "Week 8", "Iron supplementation and leafy greens.", false)
                )
        );

        Patient pat8 = new Patient(
                "pat-8", "Shankar Rao", 64, "Male", "Bidadi Industrial Town", false, ChannelType.APP,
                "+91 98456 32109", "shankar.rao@patient.in", "demo-patient-123",
                "doc-2", null, "Stage 2 Hypertension & Chronic Kidney Disease (Stage 3a)",
                List.of("Hypertension", "CKD Stage 3a"),
                "Avoid NSAID painkillers completely. Keep BP below 130/80. Repeat serum creatinine next week.",
                false, RiskLevel.MODERATE, hoursAgo(7),
                List.of(
                        new VitalReading("v-801", daysAgo(5), 152, 94, 116, 97, 98.4, 76, ChannelType.APP),
                        new VitalReading("v-802", daysAgo(3), 146, 90, 112, 98, 98.4, 74, ChannelType.APP),
                        new VitalReading("v-803", hoursAgo(7), 140, 88, 115, 98, 98.5, 75, ChannelType.APP)
                ),
                List.of(
                        new MedicationItem("m-801", "Cilnidipine", "10 mg", MedTiming.MORNING, "8:30 AM", 30, true, false, 0, 8)
                ),
                List.of(
                        new CheckInEntry("ci-801", "pat-8", hoursAgo(7), "No headache today, mild fatigue in afternoon", 98.5, 140, 88, 115, "fair", ChannelType.APP, false)
                ),
                List.of(
                        new MedicalRecord("rec-801", "pat-8", "Renal Function Test (RFT)", "reports", offsetDate(-7), "Serum Creatinine 1.6 mg/dL, eGFR 48 mL/min, Potassium 4.5 mEq/L.", true, null)
                ),
                List.of(
                        new RecoveryMilestone("rm-801", "Low-Sodium Renal Diet", "Week 1-2", "Limit salt below 3g/day and avoid processed foods.", true),
                        new RecoveryMilestone("rm-802", "Repeat Serum Creatinine", "Week 3", "Book lab draw before next cardiology call.", false)
                )
        );

        List<Appointment> appointments = List.of(
                new Appointment("appt-1", "pat-1", "doc-1", today, "09:30 AM", "High morning BP & glucose review (ASHA assisted)", AppointmentStatus.SCHEDULED, "chw_assisted"),
                new Appointment("appt-2", "pat-3", "doc-1", today, "11:00 AM", "Quarterly diabetes medication titration", AppointmentStatus.SCHEDULED, "video"),
                new Appointment("appt-3", "pat-2", "doc-2", today, "12:00 PM", "SpO2 drop & breathlessness urgent consult", AppointmentStatus.SCHEDULED, "chw_assisted"),
                new Appointment("appt-4", "pat-5", "doc-2", today, "03:00 PM", "Post-stent 3-week cardiac recovery check", AppointmentStatus.COMPLETED, "video"),
                new Appointment("appt-5", "pat-4", "doc-1", tomorrow, "11:00 AM", "Asthma inhaler review & BP follow-up", AppointmentStatus.SCHEDULED, "chw_assisted"),
                new Appointment("appt-6", "pat-8", "doc-2", dayAfter, "10:00 AM", "Renal function & hypertension review", AppointmentStatus.SCHEDULED, "video")
        );

        List<SupplyOrder> orders = List.of(
                new SupplyOrder("ord-1", "pat-1", "doc-1", OrderItemType.EQUIPMENT, "Glucometer Test Strips (Box of 50)", "Deliver via Harohalli ASHA centre for daily fasting sugar logs.", OrderStatus.DISPATCHED, daysAgo(1)),
                new SupplyOrder("ord-2", "pat-2", "doc-2", OrderItemType.EQUIPMENT, "Portable Oxygen Concentrator (5L)", "Urgent home setup by village coordinator Sunita Devi.", OrderStatus.REQUESTED, hoursAgo(2)),
                new SupplyOrder("ord-3", "pat-3", "doc-1", OrderItemType.LAB_TEST, "HbA1c & Urine Microalbumin Panel", "Morning fasting sample at Kanakapura collection point.", OrderStatus.DELIVERED, daysAgo(3))
        );

        List<EscalationAlert> escalations = List.of(
                new EscalationAlert("esc-1", "pat-1", "Ramesh Gowda", "Threshold crossed: High BP (184/112 mmHg), High Blood Sugar (302 mg/dL) via WhatsApp check-in", "critical", hoursAgo(2), false),
                new EscalationAlert("esc-2", "pat-2", "Lakshmiamma", "Threshold crossed: Low SpO2 (90%) reported by Village Coordinator Sunita Devi", "critical", hoursAgo(2), false)
        );

        return new MediBridgeState(doctors, chw, List.of(pat1, pat2, pat3, pat4, pat5, pat6, pat7, pat8),
                appointments, orders, escalations);
    }

    public static AddonStoreState createInitialAddonState(MediBridgeState state) {
        AddonStoreState addon = new AddonStoreState();
        for (Doctor d : state.getDoctors()) {
            String digits = d.getPhone().replaceAll("[^0-9]", "");
            if (digits.length() > 10) digits = digits.substring(digits.length() - 10);
            addon.getProfiles().put(d.getId(), new UserMessagingProfile(
                    d.getId(), UserRole.DOCTOR, d.getName(), "+91", digits,
                    d.getPreferredLanguage(), d.getAlertChannel(), d.isAlertConsent()));
        }
        for (Patient p : state.getPatients()) {
            String digits = p.getPhone().replaceAll("[^0-9]", "");
            if (digits.length() > 10) digits = digits.substring(digits.length() - 10);
            addon.getProfiles().put(p.getId(), new UserMessagingProfile(
                    p.getId(), UserRole.PATIENT, p.getName(), "+91", digits,
                    p.getPreferredLanguage(), p.getAlertChannel(), p.isAlertConsent()));
        }

        MessageTemplateEngine tmpl = new MessageTemplateEngine();
        addon.getAlertLogs().add(new AlertLogEntry(
                "alog-en", Instant.now().minus(25, ChronoUnit.MINUTES).toString(),
                "doc-1", "Dr. Priya Nair", "+919845011223", UserRole.DOCTOR,
                ChannelType.WHATSAPP, ChannelType.WHATSAPP, Language.EN,
                AlertTemplateId.DOC_THRESHOLD_CROSSED,
                tmpl.render(AlertTemplateId.DOC_THRESHOLD_CROSSED, Language.EN, Map.of(
                        "patient_name", "Ramesh Gowda", "severity", "CRITICAL",
                        "value", "BP 184/112 mmHg, Sugar 302 mg/dL", "time", "08:15 AM", "link", "/doctor?patient=pat-1")),
                AlertStatus.DELIVERED, MessagingMode.DEMO, true, "/doctor?patient=pat-1", null, null, null, null
        ));
        addon.getAlertLogs().add(new AlertLogEntry(
                "alog-kn", Instant.now().minus(55, ChronoUnit.MINUTES).toString(),
                "pat-1", "Ramesh Gowda", "+919900122334", UserRole.PATIENT,
                ChannelType.WHATSAPP, ChannelType.WHATSAPP, Language.KN,
                AlertTemplateId.PAT_MISSED_DOSE,
                tmpl.render(AlertTemplateId.PAT_MISSED_DOSE, Language.KN, Map.of(
                        "patient_name", "Ramesh Gowda", "time", "8:00 AM", "medicine", "Amlodipine 5 mg")),
                AlertStatus.PREVIEW_ONLY, MessagingMode.DEMO, false, null, null, null, null, null
        ));
        return addon;
    }

    public static EmergencyDonorState createInitialDonorState() {
        EmergencyDonorState ds = new EmergencyDonorState();
        EligibilityQuestions ok = EligibilityQuestions.allEligible();

        ds.getDonors().addAll(List.of(
                new BloodDonor("edon-1", "Karthik Subramanian", 31, "male", 72, BloodGroup.O_POS,
                        "Bengaluru", "Indiranagar", "560038", "+91 90000 00101", true,
                        Language.EN, ChannelType.WHATSAPP, offsetDate(-135), true, false, 10, ok, true, true, daysAgo(30)),
                new BloodDonor("edon-2", "Ananya Deshpande", 27, "female", 58, BloodGroup.O_NEG,
                        "Bengaluru", "Koramangala", "560034", "+91 90000 00102", true,
                        Language.KN, ChannelType.BOTH, offsetDate(-160), true, false, 15, ok, true, true, daysAgo(27)),
                new BloodDonor("edon-3", "Raghavendra Rao", 36, "male", 76, BloodGroup.A_POS,
                        "Bengaluru", "Jayanagar", "560041", "+91 90000 00103", true,
                        Language.KN, ChannelType.WHATSAPP, offsetDate(-110), true, false, 10, ok, true, true, daysAgo(25)),
                new BloodDonor("edon-4", "Neha Verma", 29, "female", 54, BloodGroup.B_POS,
                        "Bengaluru", "Whitefield", "560066", "+91 90000 00104", true,
                        Language.HI, ChannelType.WHATSAPP, offsetDate(-45), true, false, 12, ok, true, true, daysAgo(24)),
                new BloodDonor("edon-5", "Senthil Murugan", 34, "male", 70, BloodGroup.B_POS,
                        "Bengaluru", "HSR Layout", "560102", "+91 90000 00105", true,
                        Language.TA, ChannelType.SMS, offsetDate(-150), true, false, 15, ok, true, true, daysAgo(20)),
                new BloodDonor("edon-6", "Lakshmi Narayana", 41, "male", 74, BloodGroup.O_POS,
                        "Bengaluru", "Malleshwaram", "560003", "+91 90000 00106", true,
                        Language.TE, ChannelType.BOTH, offsetDate(-200), true, false, 10, ok, true, true, daysAgo(18))
        ));

        ds.getRequests().addAll(List.of(
                new BloodRequest("req-1", "Meenakshi Devi", BloodGroup.O_NEG, "whole_blood", 2, RequestUrgency.CRITICAL,
                        "Victoria Hospital", "Bengaluru", "560002", "Ravi Kumar", "+91 98450 99881", "Son",
                        "Emergency surgery scheduled this evening", "Dr. Anand (MS)", true, true,
                        RequestStatus.OPEN, hoursAgo(3), hoursFromNow(21)),
                new BloodRequest("req-2", "Harish Gowda", BloodGroup.A_POS, "platelets", 1, RequestUrgency.URGENT,
                        "St. John's Medical College", "Bengaluru", "560034", "Sumanth", "+91 98450 99882", "Brother",
                        "Dengue platelet support", "Ward 4B", true, true,
                        RequestStatus.DONORS_NOTIFIED, hoursAgo(5), hoursFromNow(19))
        ));

        ds.getOrganPledges().add(new OrganPledge(
                "pledge-1", "MB-ODP-2026-1042", "Ananya Deshpande", 27, "female", BloodGroup.O_NEG,
                "Bengaluru", "+91 90000 00102", "ananya@example.in", Language.KN, "after_death",
                true, List.of("kidneys", "liver", "corneas", "heart"), List.of(), "",
                "Suresh Deshpande", "Father", "+91 90000 00999", true, true,
                "Ananya Deshpande", offsetDate(-10), "active", daysAgo(10), daysAgo(10)
        ));

        return ds;
    }
}
