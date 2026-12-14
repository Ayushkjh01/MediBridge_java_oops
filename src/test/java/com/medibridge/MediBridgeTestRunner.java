package com.medibridge;

import com.medibridge.model.clinical.*;
import com.medibridge.model.donor.*;
import com.medibridge.model.enums.*;
import com.medibridge.model.health.EvaluatedHealthParam;
import com.medibridge.model.health.PatientRangeOverride;
import com.medibridge.model.health.SimpleExplanation;
import com.medibridge.model.messaging.AddonStoreState;
import com.medibridge.model.messaging.AlertLogEntry;
import com.medibridge.model.messaging.UserMessagingProfile;
import com.medibridge.model.users.Patient;
import com.medibridge.repository.SeedDataFactory;
import com.medibridge.server.MediBridgeHttpServer;
import com.medibridge.service.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

/**
 * Pure Java OOP test suite verifying clinical rules, reference ranges,
 * messaging safeguards, and emergency donor hub logic.
 */
public class MediBridgeTestRunner {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testSeedDataAndPolymorphicUsers();
        testVitalThresholdsAndCheckInEscalation();
        testMedicationEscalationAndStreak();
        testSosAppointmentsAndSupplyOrders();
        testRoleSeparationAndRecoveryProgress();
        testDeterministicReferenceRangesAndMultilingualFallback();
        testMessagingConsentQuietHoursAndSmsFallback();
        testDonorCompatibilityEligibilityAndRanking();
        testOrganPledgeValidationAndAadhaarGuard();
        testHttpServerEndpoints();

        System.out.printf("%nMediBridge Java Test Results: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testSeedDataAndPolymorphicUsers() {
        MediBridgeState state = SeedDataFactory.createInitialMediBridgeState();
        assertEq(8, state.getPatients().size(), "seed has 8 patients");
        assertEq(2, state.getDoctors().size(), "seed has 2 doctors");
        assertEq("Sunita Devi", state.getVillageHealthWorker().getName(), "seed has CHW Sunita Devi");

        AuthService auth = new AuthService();
        assertTrue(auth.loginDoctor(state, "priya.nair@medibridge.org", "demo-doctor-123").isPresent(), "doctor login by email");
        assertTrue(auth.loginPatientByOtp(state, "9900122334", "1234").isPresent(), "patient OTP login");
    }

    private static void testVitalThresholdsAndCheckInEscalation() {
        ClinicalDecisionService svc = new ClinicalDecisionService();
        assertFalse(svc.evaluateVitalThresholds(120, 80, 110, 98, 98.4).crossed(), "normal vitals do not cross");
        var crit = svc.evaluateVitalThresholds(182, 112, 310, 90, 102.8);
        assertTrue(crit.crossed(), "critical vitals cross thresholds");
        assertEq(4, crit.reasons().size(), "all 4 critical thresholds detected");

        MediBridgeState state = SeedDataFactory.createInitialMediBridgeState();
        Patient pat3 = state.findPatientById("pat-3").orElseThrow();
        assertFalse(pat3.isCritical(), "pat-3 starts non-critical");

        var res = svc.applyDailyCheckIn(state, "pat-3", "Severe headache", 99.0, 185, 114, 295, 96, "unwell", ChannelType.APP, "2026-12-05T10:00:00Z");
        assertTrue(res.escalated(), "check-in crossing threshold escalates");
        assertTrue(pat3.isCritical(), "pat-3 becomes critical");
        assertEq(RiskLevel.CRITICAL, pat3.getRiskLevel(), "pat-3 riskLevel becomes CRITICAL");
    }

    private static void testMedicationEscalationAndStreak() {
        ClinicalDecisionService svc = new ClinicalDecisionService();
        MediBridgeState state = SeedDataFactory.createInitialMediBridgeState();

        var miss1 = svc.markMedicationDose(state, "pat-3", "m-301", false, "2026-12-05T08:00:00Z");
        assertFalse(miss1.escalated(), "1 missed dose does not escalate");

        var miss2 = svc.markMedicationDose(state, "pat-3", "m-301", false, "2026-12-05T20:00:00Z");
        assertTrue(miss2.escalated(), "2 consecutive missed doses auto-escalate");
        assertTrue(state.findPatientById("pat-3").orElseThrow().isCritical(), "patient moved to critical");

        svc.markMedicationDose(state, "pat-1", "m-102", true, null);
        MedicationItem m102 = state.findPatientById("pat-1").orElseThrow().getMedications().stream()
                .filter(m -> m.getId().equals("m-102")).findFirst().orElseThrow();
        assertTrue(m102.isTakenToday(), "med marked takenToday");
        assertEq(0, m102.getMissedConsecutive(), "taken resets consecutive misses");
        assertEq(1, m102.getStreakDays(), "taken increments streak");
    }

    private static void testSosAppointmentsAndSupplyOrders() {
        ClinicalDecisionService svc = new ClinicalDecisionService();
        MediBridgeState state = SeedDataFactory.createInitialMediBridgeState();

        EscalationAlert sos = svc.triggerPatientSOS(state, "pat-5", "Chest discomfort", null);
        assertTrue(sos != null && "sos".equals(sos.getSeverity()), "SOS creates sos escalation");
        assertTrue(state.findPatientById("pat-5").orElseThrow().isCritical(), "SOS elevates patient to critical");

        Appointment appt = svc.bookAppointment(state, "pat-3", "doc-2", "2026-12-06", "03:00 PM", "Cardiac check", "video");
        assertEq(AppointmentStatus.SCHEDULED, appt.getStatus(), "booked appt scheduled");
        svc.rescheduleAppointment(state, appt.getId(), "2026-12-07", "04:30 PM");
        assertEq("2026-12-07", appt.getDate(), "rescheduled date updated");
        svc.cancelAppointment(state, appt.getId());
        assertEq(AppointmentStatus.CANCELLED, appt.getStatus(), "cancelled appt updated");

        SupplyOrder ord = svc.createSupplyOrder(state, "pat-4", "doc-1", OrderItemType.EQUIPMENT, "Pulse Oximeter", "Deliver via ASHA", null);
        assertEq(OrderStatus.REQUESTED, ord.getStatus(), "order starts Requested");
        svc.advanceSupplyOrderStatus(state, ord.getId());
        assertEq(OrderStatus.DISPATCHED, ord.getStatus(), "order advances to Dispatched");
        svc.advanceSupplyOrderStatus(state, ord.getId());
        assertEq(OrderStatus.DELIVERED, ord.getStatus(), "order advances to Delivered");
    }

    private static void testRoleSeparationAndRecoveryProgress() {
        AuthService auth = new AuthService();
        assertFalse(auth.canAccessRoleRoute(null, UserRole.DOCTOR), "null blocked");
        assertFalse(auth.canAccessRoleRoute(UserRole.PATIENT, UserRole.DOCTOR), "patient blocked from doctor");
        assertFalse(auth.canAccessRoleRoute(UserRole.DOCTOR, UserRole.PATIENT), "doctor blocked from patient");
        assertTrue(auth.canAccessRoleRoute(UserRole.DOCTOR, UserRole.DOCTOR), "doctor allowed in doctor");

        MediBridgeState state = SeedDataFactory.createInitialMediBridgeState();
        Patient p5 = state.findPatientById("pat-5").orElseThrow();
        assertEq(67, p5.getRecoveryProgressPercent(), "pat-5 has 2/3 milestones completed = 67%");
    }

    private static void testDeterministicReferenceRangesAndMultilingualFallback() {
        HealthParameterEvaluator eval = new HealthParameterEvaluator();
        assertEq(HealthStatusLevel.GREEN, eval.computeParameterStatus(HealthParamKey.SYSTOLIC_BP, 118, null), "BP 118 green");
        assertEq(HealthStatusLevel.AMBER, eval.computeParameterStatus(HealthParamKey.SYSTOLIC_BP, 142, null), "BP 142 amber");
        assertEq(HealthStatusLevel.RED, eval.computeParameterStatus(HealthParamKey.SYSTOLIC_BP, 184, null), "BP 184 red");

        assertEq(HealthStatusLevel.GREEN, eval.computeParameterStatus(HealthParamKey.SYSTOLIC_BP, 142,
                new PatientRangeOverride(90, 145, 85.0, 165)), "custom override makes 142 green");

        MediBridgeState state = SeedDataFactory.createInitialMediBridgeState();
        List<EvaluatedHealthParam> p1Params = eval.extractPatientParameters(state.findPatientById("pat-1").orElseThrow(), Map.of());
        assertTrue(p1Params.stream().anyMatch(p -> p.getStatus() == HealthStatusLevel.RED), "pat-1 has red params");

        SimpleExplanation knExp = eval.getOfflineFallbackExplanation(p1Params.get(0), Language.KN);
        assertTrue(knExp.getOneLiner().length() > 5, "Kannada plain-language explanation generated");
    }

    private static void testMessagingConsentQuietHoursAndSmsFallback() {
        MediBridgeState state = SeedDataFactory.createInitialMediBridgeState();
        AddonStoreState addon = SeedDataFactory.createInitialAddonState(state);
        MessagingService msg = new MessagingService();

        UserMessagingProfile noConsent = new UserMessagingProfile("pat-x", UserRole.PATIENT, "Test", "+91", "9999999999", Language.EN, ChannelType.WHATSAPP, false);
        var blockedConsent = msg.sendAlert(addon, new MessagingService.SendAlertRequest(
                noConsent, ChannelType.WHATSAPP, Language.EN, AlertTemplateId.PAT_MISSED_DOSE, Map.of(), null, false, null, null, null, null, false, null, true));
        assertFalse(blockedConsent.sentOrLogged(), "consent=false blocks alert");
        assertEq("no_consent", blockedConsent.blockedReason(), "blockedReason=no_consent");

        ZonedDateTime night = ZonedDateTime.of(2026, 6, 1, 23, 30, 0, 0, ZoneId.of("UTC"));
        UserMessagingProfile pat1 = addon.getProfiles().get("pat-1");
        var quietBlocked = msg.sendAlert(addon, new MessagingService.SendAlertRequest(
                pat1, ChannelType.WHATSAPP, Language.EN, AlertTemplateId.PAT_MISSED_CHECKIN, Map.of(), null, false, null, AlertTemplateId.PAT_MISSED_CHECKIN, null, null, false, night, true));
        assertEq("quiet_hours", quietBlocked.blockedReason(), "non-critical blocked during quiet hours");

        var sosBypass = msg.sendAlert(addon, new MessagingService.SendAlertRequest(
                pat1, ChannelType.WHATSAPP, Language.EN, AlertTemplateId.DOC_SOS_PRESSED, Map.of("patient_name", "Ramesh", "time", "23:30", "value", "SOS", "link", "/doctor"), null, true, null, AlertTemplateId.DOC_SOS_PRESSED, null, null, false, night, true));
        assertTrue(sosBypass.sentOrLogged(), "critical SOS bypasses quiet hours");

        // Provider mode disabled + fallbackToSms enabled -> WhatsApp fails, SMS fallback logged
        addon.getSettings().setMode(MessagingMode.PROVIDER);
        addon.getSettings().setProviderEndpointFlag(false);
        addon.getSettings().setFallbackToSms(true);
        var fbRes = msg.sendAlert(addon, new MessagingService.SendAlertRequest(
                pat1, ChannelType.WHATSAPP, Language.EN, AlertTemplateId.MANUAL_DOCTOR_NOTE, Map.of("patient_name", "Ramesh", "doctor_name", "Dr. Priya", "value", "Check BP"), null, true, null, null, null, null, true, null, true));
        assertTrue(fbRes.logs().stream().anyMatch(l -> l.getEffectiveChannel() == ChannelType.SMS), "auto-fallback to SMS logged");
    }

    private static void testDonorCompatibilityEligibilityAndRanking() {
        EmergencyDonorHubService svc = new EmergencyDonorHubService();
        assertTrue(svc.canDonateBlood(BloodGroup.O_NEG, BloodGroup.AB_POS), "O- donates to AB+");
        assertFalse(svc.canDonateBlood(BloodGroup.O_POS, BloodGroup.O_NEG), "O+ cannot donate to O-");
        assertFalse(svc.canDonateBlood(BloodGroup.A_POS, BloodGroup.B_POS), "A+ cannot donate to B+");

        LocalDate today = LocalDate.of(2026, 12, 5);
        DonationRulesConfig cfg = DonationRulesConfig.defaultRules();
        EligibilityResult maleRecent = svc.evaluateDonorEligibility(29, "male", 68, "2026-10-01", EligibilityQuestions.allEligible(), cfg, today);
        assertEq(EligibilityStatus.NOT_ELIGIBLE, maleRecent.getStatus(), "male 2mo gap not eligible");
        assertEq("2027-01-01", maleRecent.getNextEligibleDate(), "male next eligible date +3mo");

        EligibilityResult femaleRecent = svc.evaluateDonorEligibility(29, "female", 56, "2026-08-15", EligibilityQuestions.allEligible(), cfg, today);
        assertEq(EligibilityStatus.NOT_ELIGIBLE, femaleRecent.getStatus(), "female 3.5mo gap not eligible (4mo rule)");

        EmergencyDonorState ds = SeedDataFactory.createInitialDonorState();
        BloodRequest req = ds.getRequests().get(0); // O- in Bengaluru
        List<RankedDonorMatch> matches = svc.rankMatchingDonors(req, ds.getDonors(), cfg, today);
        assertTrue(!matches.isEmpty(), "found O- compatible donors");
        assertEq(BloodGroup.O_NEG, matches.get(0).getDonor().getBloodGroup(), "exact O- donor ranked first");
    }

    private static void testOrganPledgeValidationAndAadhaarGuard() {
        EmergencyDonorHubService svc = new EmergencyDonorHubService();
        List<String> errs = svc.validateOrganPledge("Test Person", 25, "Bengaluru", "9845012345", true,
                List.of("kidneys"), "Kin", "Father", "9845099999", true, true, "Test Person", "ID 1234 5678 9012");
        assertTrue(errs.stream().anyMatch(e -> e.contains("Aadhaar")), "Aadhaar pattern rejected in notes");

        List<String> ok = svc.validateOrganPledge("Test Person", 25, "Bengaluru", "9845012345", true,
                List.of("kidneys"), "Kin", "Father", "9845099999", true, true, "Test Person", "No notes");
        assertEq(0, ok.size(), "valid organ pledge passes");
    }

    private static void testHttpServerEndpoints() {
        MediBridgeContext ctx = new MediBridgeContext();
        MediBridgeHttpServer srv = new MediBridgeHttpServer(ctx, 0);
        try {
            srv.start();
            int port = srv.getBoundPort();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> health = client.send(
                    HttpRequest.newBuilder().uri(URI.create("http://127.0.0.1:" + port + "/api/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEq(200, health.statusCode(), "GET /api/health returns 200");
            assertTrue(health.body().contains("\"ok\":true"), "GET /api/health contains ok:true");

            HttpResponse<String> webUi = client.send(
                    HttpRequest.newBuilder().uri(URI.create("http://127.0.0.1:" + port + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEq(200, webUi.statusCode(), "GET / serves web/index.html");
            assertTrue(webUi.body().contains("MediBridge"), "Web UI contains MediBridge title");

            HttpResponse<String> login = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"role\":\"doctor\",\"identifier\":\"priya.nair@medibridge.org\",\"password\":\"demo-doctor-123\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEq(200, login.statusCode(), "POST /api/auth/login returns 200");
            assertTrue(login.body().contains("doc-1"), "Doctor login returns doc-1");

            HttpResponse<String> hv = client.send(
                    HttpRequest.newBuilder().uri(URI.create("http://127.0.0.1:" + port + "/api/health-view?patientId=pat-1")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEq(200, hv.statusCode(), "GET /api/health-view returns 200");
            assertTrue(hv.body().contains("systolicBP"), "Health view includes systolicBP");

            HttpResponse<String> decode = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create("http://127.0.0.1:" + port + "/api/ai/decode-prescription"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"textNote\":\"Metformin 500mg OD after breakfast\",\"targetLanguage\":\"hi\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            if (ctx.getAiService().isConfigured()) {
                assertTrue(decode.statusCode() == 200 || decode.statusCode() == 500, "POST /api/ai/decode-prescription handled configured key");
                assertTrue(decode.body().contains("plainExplanation") || decode.body().contains("Gemini API error"), "Decode returned response or Gemini API status");
            } else {
                assertEq(200, decode.statusCode(), "POST /api/ai/decode-prescription returns 200 in offline fallback");
                assertTrue(decode.body().contains("Metformin"), "Offline text decode extracts Metformin");
                assertTrue(decode.body().contains("patientIssue"), "Decode response includes patientIssue");
                assertTrue(decode.body().contains("advisedTestsAndCare"), "Decode response includes advisedTestsAndCare");
            }
        } catch (Exception e) {
            failed++;
            System.err.println("FAIL [HTTP server smoke test]: " + e.getMessage());
        } finally {
            srv.stop();
        }
    }

    private static void assertTrue(boolean cond, String label) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL: " + label);
        }
    }

    private static void assertFalse(boolean cond, String label) {
        assertTrue(!cond, label);
    }

    private static void assertEq(Object expected, Object actual, String label) {
        if (expected == null ? actual == null : expected.equals(actual)) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL [" + label + "]: expected=" + expected + " actual=" + actual);
        }
    }
}
