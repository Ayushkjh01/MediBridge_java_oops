package com.medibridge.server;

import com.medibridge.model.clinical.*;
import com.medibridge.model.donor.*;
import com.medibridge.model.enums.*;
import com.medibridge.model.health.EvaluatedHealthParam;
import com.medibridge.model.health.PatientRangeOverride;
import com.medibridge.model.messaging.UserMessagingProfile;
import com.medibridge.model.users.Doctor;
import com.medibridge.model.users.Patient;
import com.medibridge.repository.StateSerializer;
import com.medibridge.service.*;
import com.medibridge.util.EnvLoader;
import com.medibridge.util.JsonCodec;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.Executors;

/**
 * Pure Java HTTP Server (replaces Node/Express server.ts) powered by JDK com.sun.net.httpserver.HttpServer.
 * Exposes all AI endpoints, WhatsApp/SMS provider endpoints, and full Java OOP clinical/donor REST APIs,
 * and serves the frontend static bundle from ./dist if built.
 */
public class MediBridgeHttpServer {
    private final MediBridgeContext ctx;
    private final int port;
    private HttpServer server;

    public MediBridgeHttpServer(MediBridgeContext ctx, int port) {
        this.ctx = ctx;
        this.port = port;
    }

    public void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        // Health & Status
        server.createContext("/api/health", ex -> handleJson(ex, () -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ok", true);
            m.put("runtime", "Java " + System.getProperty("java.version"));
            m.put("geminiConfigured", ctx.getAiService().isConfigured());
            m.put("whatsappConfigured", EnvLoader.get("WHATSAPP_PHONE_NUMBER_ID") != null && EnvLoader.get("WHATSAPP_ACCESS_TOKEN") != null);
            m.put("smsConfigured", (EnvLoader.get("TWILIO_ACCOUNT_SID") != null && EnvLoader.get("TWILIO_AUTH_TOKEN") != null)
                    || EnvLoader.get("MSG91_AUTH_KEY") != null);
            return m;
        }));

        // AI Endpoints (1:1 contract with original server.ts)
        server.createContext("/api/ai/summarise-patient", ex -> handlePostJson(ex, body -> {
            return ctx.getAiService().summarisePatientRaw(body);
        }));

        server.createContext("/api/ai/decode-prescription", ex -> handlePostJson(ex, body -> {
            String textNote = JsonCodec.asString(body, "textNote", "");
            String imgB64 = JsonCodec.asString(body, "imageBase64", null);
            String imgMime = JsonCodec.asString(body, "imageMimeType", "image/jpeg");
            Language lang = Language.fromCode(JsonCodec.asString(body, "targetLanguage", "en"));
            AiService.DecodedPrescriptionResult res = ctx.getAiService().decodePrescription(textNote, imgB64, imgMime, lang);

            List<Map<String, Object>> medsList = res.medicines().stream().map(med -> {
                Map<String, Object> mm = new LinkedHashMap<>();
                mm.put("name", med.name());
                mm.put("dose", med.dose());
                mm.put("timing", med.timing());
                mm.put("timingDetail", med.timingDetail());
                mm.put("durationDays", med.durationDays());
                return mm;
            }).toList();

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("patientIssue", res.patientIssue());
            out.put("plainExplanation", res.plainExplanation());
            out.put("medicines", medsList);
            out.put("advisedTestsAndCare", res.advisedTestsAndCare());
            out.put("precautions", res.precautions());
            out.put("fromAi", res.fromAi());
            if (res.warning() != null) out.put("warning", res.warning());
            return out;
        }));

        server.createContext("/api/ai/recovery-roadmap", ex -> handlePostJson(ex, body -> {
            String patientName = JsonCodec.asString(body, "patientName", "Patient");
            int age = JsonCodec.asInt(body, "age", 45);
            String diagnosis = JsonCodec.asString(body, "diagnosis", "");
            String doctorNotes = JsonCodec.asString(body, "doctorNotes", "");
            Language lang = Language.fromCode(JsonCodec.asString(body, "targetLanguage", "en"));
            List<AiService.RoadmapStep> steps = ctx.getAiService().generateRecoveryRoadmap(patientName, age, diagnosis, doctorNotes, lang);
            List<Map<String, Object>> list = steps.stream().map(s -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("title", s.title());
                m.put("timeframe", s.timeframe());
                m.put("description", s.description());
                return m;
            }).toList();
            return Map.of("milestones", list);
        }));

        server.createContext("/api/ai/simple-explanation", ex -> handlePostJson(ex, body -> {
            return ctx.getAiService().explainHealthParameterRaw(body);
        }));

        server.createContext("/api/ai/draft-alert", ex -> handlePostJson(ex, body -> {
            String patientName = JsonCodec.asString(body, "patientName", "");
            String doctorName = JsonCodec.asString(body, "doctorName", "their doctor");
            String reason = JsonCodec.asString(body, "reason", "");
            String channel = JsonCodec.asString(body, "channel", "whatsapp");
            Language lang = Language.fromCode(JsonCodec.asString(body, "targetLanguage", "en"));
            String text = ctx.getAiService().draftAlertMessage(patientName, doctorName, reason, channel, lang);
            return Map.of("messageText", text);
        }));

        // Provider SMS / WhatsApp Endpoint (1:1 contract with server.ts)
        server.createContext("/api/send-alert", ex -> handleSendAlertEndpoint(ex));

        // Full Java OOP Domain APIs
        server.createContext("/api/state", ex -> handleJson(ex, () -> StateSerializer.serializeState(ctx.getState())));

        server.createContext("/api/auth/login", ex -> handlePostJson(ex, body -> {
            String role = JsonCodec.asString(body, "role", "patient");
            String mode = JsonCodec.asString(body, "mode", "password");
            String identifier = JsonCodec.asString(body, "identifier", "");
            String password = JsonCodec.asString(body, "password", "");
            String otpCode = JsonCodec.asString(body, "otpCode", "");

            if ("doctor".equalsIgnoreCase(role)) {
                Optional<Doctor> doc = ctx.getAuthService().loginDoctor(ctx.getState(), identifier, password);
                if (doc.isEmpty()) throw new IllegalArgumentException("Invalid doctor credentials.");
                return Map.of("ok", true, "role", "doctor", "userId", doc.get().getId(), "user", StateSerializer.serializeDoctor(doc.get()));
            }
            Optional<Patient> pat = "otp".equalsIgnoreCase(mode)
                    ? ctx.getAuthService().loginPatientByOtp(ctx.getState(), identifier, otpCode)
                    : ctx.getAuthService().loginPatientByPassword(ctx.getState(), identifier, password);
            if (pat.isEmpty()) throw new IllegalArgumentException("Invalid patient credentials or OTP.");
            return Map.of("ok", true, "role", "patient", "userId", pat.get().getId(), "user", StateSerializer.serializePatient(pat.get()));
        }));

        server.createContext("/api/check-ins", ex -> handlePostJson(ex, body -> {
            String patientId = JsonCodec.asString(body, "patientId", "");
            String symptoms = JsonCodec.asString(body, "symptoms", "");
            double temp = JsonCodec.asDouble(body, "temperatureF", 98.4);
            int sbp = JsonCodec.asInt(body, "systolicBP", 120);
            int dbp = JsonCodec.asInt(body, "diastolicBP", 80);
            int sugar = JsonCodec.asInt(body, "bloodSugar", 110);
            Integer spo2 = body.containsKey("spo2") ? JsonCodec.asInt(body, "spo2", 97) : null;
            String mood = JsonCodec.asString(body, "mood", "fair");
            ChannelType ch = ChannelType.fromCode(JsonCodec.asString(body, "channel", "app"));

            ClinicalDecisionService.ActionOutcome outcome = ctx.getClinicalService().applyDailyCheckIn(
                    ctx.getState(), patientId, symptoms, temp, sbp, dbp, sugar, spo2, mood, ch, null);
            return Map.of("escalated", outcome.escalated(), "reasons", outcome.reasons(), "message", outcome.message());
        }));

        server.createContext("/api/medications/dose", ex -> handlePostJson(ex, body -> {
            String patientId = JsonCodec.asString(body, "patientId", "");
            String medId = JsonCodec.asString(body, "medId", "");
            boolean taken = "taken".equalsIgnoreCase(JsonCodec.asString(body, "action", "taken"));
            ClinicalDecisionService.ActionOutcome outcome = ctx.getClinicalService().markMedicationDose(
                    ctx.getState(), patientId, medId, taken, null);
            return Map.of("escalated", outcome.escalated(), "reasons", outcome.reasons(), "message", outcome.message());
        }));

        server.createContext("/api/sos", ex -> handlePostJson(ex, body -> {
            String patientId = JsonCodec.asString(body, "patientId", "");
            String note = JsonCodec.asString(body, "note", "");
            EscalationAlert alert = ctx.getClinicalService().triggerPatientSOS(ctx.getState(), patientId, note, null);
            if (alert == null) throw new IllegalArgumentException("Patient not found.");
            return Map.of("ok", true, "escalation", StateSerializer.serializeEscalation(alert));
        }));

        server.createContext("/api/appointments", ex -> handlePostJson(ex, body -> {
            String action = JsonCodec.asString(body, "action", "book");
            if ("reschedule".equalsIgnoreCase(action)) {
                boolean ok = ctx.getClinicalService().rescheduleAppointment(ctx.getState(),
                        JsonCodec.asString(body, "appointmentId", ""),
                        JsonCodec.asString(body, "date", ""),
                        JsonCodec.asString(body, "slot", ""));
                return Map.of("ok", ok);
            } else if ("cancel".equalsIgnoreCase(action)) {
                boolean ok = ctx.getClinicalService().cancelAppointment(ctx.getState(),
                        JsonCodec.asString(body, "appointmentId", ""));
                return Map.of("ok", ok);
            }
            Appointment appt = ctx.getClinicalService().bookAppointment(ctx.getState(),
                    JsonCodec.asString(body, "patientId", ""),
                    JsonCodec.asString(body, "doctorId", "doc-1"),
                    JsonCodec.asString(body, "date", LocalDate.now().toString()),
                    JsonCodec.asString(body, "slot", "10:00 AM"),
                    JsonCodec.asString(body, "reason", "Follow-up"),
                    JsonCodec.asString(body, "channel", "video"));
            return Map.of("ok", true, "appointment", StateSerializer.serializeAppointment(appt));
        }));

        server.createContext("/api/orders", ex -> handlePostJson(ex, body -> {
            String action = JsonCodec.asString(body, "action", "create");
            if ("advance".equalsIgnoreCase(action)) {
                Optional<SupplyOrder> upd = ctx.getClinicalService().advanceSupplyOrderStatus(
                        ctx.getState(), JsonCodec.asString(body, "orderId", ""));
                if (upd.isEmpty()) throw new IllegalArgumentException("Order not found.");
                return Map.of("ok", true, "order", StateSerializer.serializeOrder(upd.get()));
            }
            SupplyOrder ord = ctx.getClinicalService().createSupplyOrder(ctx.getState(),
                    JsonCodec.asString(body, "patientId", ""),
                    JsonCodec.asString(body, "doctorId", "doc-1"),
                    OrderItemType.fromCode(JsonCodec.asString(body, "itemType", "medicine")),
                    JsonCodec.asString(body, "itemName", "Prescription Refill"),
                    JsonCodec.asString(body, "instructions", ""),
                    null);
            return Map.of("ok", true, "order", StateSerializer.serializeOrder(ord));
        }));

        server.createContext("/api/health-view", ex -> handleJson(ex, () -> {
            Map<String, String> q = queryParams(ex.getRequestURI().getRawQuery());
            String patientId = q.getOrDefault("patientId", "pat-1");
            Patient p = ctx.getState().findPatientById(patientId)
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found."));
            List<EvaluatedHealthParam> params = ctx.getHealthEvaluator().extractPatientParameters(
                    p, ctx.getAddonState().getCustomRanges().get(patientId));
            return Map.of("patientId", patientId,
                    "parameters", params.stream().map(StateSerializer::serializeEvaluatedParam).toList());
        }));

        server.createContext("/api/alerts/logs", ex -> handleJson(ex, () ->
                Map.of("logs", ctx.getAddonState().getAlertLogs().stream().map(StateSerializer::serializeAlertLog).toList())));

        server.createContext("/api/alerts/send", ex -> handlePostJson(ex, body -> {
            String userId = JsonCodec.asString(body, "recipientId", "pat-1");
            UserMessagingProfile profile = ctx.getAddonState().getProfiles().get(userId);
            if (profile == null) throw new IllegalArgumentException("Recipient messaging profile not found.");
            AlertTemplateId tmpl = AlertTemplateId.fromCode(JsonCodec.asString(body, "templateId", "manual_doctor_note"));
            Language lang = Language.fromCode(JsonCodec.asString(body, "language", profile.getPreferredLanguage().getCode()));
            ChannelType ch = ChannelType.fromCode(JsonCodec.asString(body, "channel", profile.getPreferredChannel().getCode()));
            boolean critical = JsonCodec.asBoolean(body, "isCritical", false);
            String customMsg = JsonCodec.asString(body, "message", null);

            MessagingService.SendAlertResult res = ctx.getMessagingService().sendAlert(
                    ctx.getAddonState(),
                    new MessagingService.SendAlertRequest(profile, ch, lang, tmpl, Map.of("value", customMsg != null ? customMsg : ""),
                            customMsg, critical, null, null, JsonCodec.asString(body, "senderId", "doc-1"),
                            JsonCodec.asString(body, "senderName", "Doctor"), critical, null, true)
            );
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("sentOrLogged", res.sentOrLogged());
            if (res.blockedReason() != null) out.put("blockedReason", res.blockedReason());
            if (res.whatsappUrl() != null) out.put("whatsappUrl", res.whatsappUrl());
            if (res.smsUrl() != null) out.put("smsUrl", res.smsUrl());
            out.put("logs", res.logs().stream().map(StateSerializer::serializeAlertLog).toList());
            return out;
        }));

        server.createContext("/api/donors", ex -> {
            if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
                handlePostJson(ex, body -> {
                    BloodDonor donor = new BloodDonor(
                            "edon-" + UUID.randomUUID().toString().substring(0, 6),
                            JsonCodec.asString(body, "fullName", "Donor"),
                            JsonCodec.asInt(body, "age", 28),
                            JsonCodec.asString(body, "sex", "male"),
                            JsonCodec.asDouble(body, "weightKg", 65),
                            BloodGroup.fromLabel(JsonCodec.asString(body, "bloodGroup", "O+")),
                            JsonCodec.asString(body, "city", "Bengaluru"),
                            JsonCodec.asString(body, "area", "Central"),
                            JsonCodec.asString(body, "pinCode", "560001"),
                            JsonCodec.asString(body, "mobile", "9000000000"),
                            true,
                            Language.fromCode(JsonCodec.asString(body, "preferredLanguage", "en")),
                            ChannelType.fromCode(JsonCodec.asString(body, "preferredChannel", "whatsapp")),
                            JsonCodec.asString(body, "lastDonationDate", null),
                            true, false, 15, EligibilityQuestions.allEligible(), true, true, Instant.now().toString()
                    );
                    ctx.getDonorState().getDonors().add(0, donor);
                    EligibilityResult elig = ctx.getDonorService().evaluateDonorEligibility(
                            donor.getAge(), donor.getSex(), donor.getWeightKg(), donor.getLastDonationDate(),
                            donor.getEligibilityQuestions(), ctx.getDonationRules(), LocalDate.now(ZoneOffset.UTC));
                    return Map.of("ok", true, "donor", StateSerializer.serializeDonor(donor), "eligibilityStatus", elig.getStatus().getCode());
                });
            } else {
                handleJson(ex, () -> StateSerializer.serializeDonorState(ctx.getDonorState()));
            }
        });

        server.createContext("/api/requests/match", ex -> handleJson(ex, () -> {
            Map<String, String> q = queryParams(ex.getRequestURI().getRawQuery());
            BloodGroup bg = BloodGroup.fromLabel(q.getOrDefault("bloodGroup", "O+"));
            String city = q.getOrDefault("city", "Bengaluru");
            String pin = q.getOrDefault("pinCode", "560038");
            BloodRequest probe = new BloodRequest("probe", "Patient", bg, "whole_blood", 1,
                    RequestUrgency.URGENT, "Hospital", city, pin, "Req", "9999999999", "Family", "", "", false, true,
                    RequestStatus.OPEN, Instant.now().toString(), Instant.now().plus(24, ChronoUnit.HOURS).toString());
            List<RankedDonorMatch> matches = ctx.getDonorService().rankMatchingDonors(
                    probe, ctx.getDonorState().getDonors(), ctx.getDonationRules(), LocalDate.now(ZoneOffset.UTC));
            return Map.of("matches", matches.stream().map(m -> Map.of(
                    "donor", StateSerializer.serializeDonor(m.getDonor()),
                    "matchType", m.getMatchType(),
                    "approximateDistanceKm", m.getApproximateDistanceKm(),
                    "eligibilityStatus", m.getEligibility().getStatus().getCode(),
                    "eligibilityReasons", m.getEligibility().getReasons(),
                    "score", m.getScore()
            )).toList());
        }));

        server.createContext("/api/escalations/acknowledge", ex -> handlePostJson(ex, body -> {
            boolean ok = ctx.getClinicalService().acknowledgeEscalation(ctx.getState(), JsonCodec.asString(body, "escalationId", ""));
            return Map.of("ok", ok);
        }));

        server.createContext("/api/patients/notes", ex -> handlePostJson(ex, body -> {
            Patient p = ctx.getState().findPatientById(JsonCodec.asString(body, "patientId", ""))
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found."));
            p.setDoctorNotes(JsonCodec.asString(body, "doctorNotes", ""));
            return Map.of("ok", true);
        }));

        server.createContext("/api/medications/import", ex -> handlePostJson(ex, body -> {
            String pid = JsonCodec.asString(body, "patientId", "");
            Object raw = body.get("medicines");
            List<MedicationItem> items = new ArrayList<>();
            if (raw instanceof List<?> list) {
                for (Object obj : list) {
                    if (obj instanceof Map<?, ?> rm) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> m = (Map<String, Object>) rm;
                        items.add(new MedicationItem(
                                "med-" + UUID.randomUUID().toString().substring(0, 6),
                                JsonCodec.asString(m, "name", "Medicine"),
                                JsonCodec.asString(m, "dose", "1 tab"),
                                MedTiming.fromCode(JsonCodec.asString(m, "timing", "morning")),
                                JsonCodec.asString(m, "timingDetail", "After food"),
                                JsonCodec.asInt(m, "durationDays", 7),
                                false, false, 0, 0
                        ));
                    }
                }
            }
            ctx.getClinicalService().addMedicationsFromDecoded(ctx.getState(), pid, items);
            return Map.of("ok", true, "addedCount", items.size());
        }));

        server.createContext("/api/records", ex -> handlePostJson(ex, body -> {
            MedicalRecord rec = ctx.getClinicalService().addMedicalRecord(
                    ctx.getState(),
                    JsonCodec.asString(body, "patientId", ""),
                    JsonCodec.asString(body, "title", "Uploaded Record"),
                    JsonCodec.asString(body, "category", "reports"),
                    JsonCodec.asString(body, "date", LocalDate.now().toString()),
                    JsonCodec.asString(body, "summary", ""),
                    JsonCodec.asBoolean(body, "sharedWithDoctor", true),
                    JsonCodec.asString(body, "fileName", null)
            );
            if (rec == null) throw new IllegalArgumentException("Patient not found.");
            return Map.of("ok", true, "id", rec.getId());
        }));

        server.createContext("/api/records/toggle-share", ex -> handlePostJson(ex, body -> {
            boolean ok = ctx.getClinicalService().toggleRecordShare(
                    ctx.getState(),
                    JsonCodec.asString(body, "patientId", ""),
                    JsonCodec.asString(body, "recordId", "")
            );
            return Map.of("ok", ok);
        }));

        server.createContext("/api/roadmap/toggle", ex -> handlePostJson(ex, body -> {
            boolean ok = ctx.getClinicalService().toggleRoadmapMilestone(
                    ctx.getState(),
                    JsonCodec.asString(body, "patientId", ""),
                    JsonCodec.asString(body, "milestoneId", "")
            );
            return Map.of("ok", ok);
        }));

        server.createContext("/api/roadmap/replace", ex -> handlePostJson(ex, body -> {
            Patient p = ctx.getState().findPatientById(JsonCodec.asString(body, "patientId", ""))
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found."));
            List<RecoveryMilestone> steps = new ArrayList<>();
            Object raw = body.get("milestones");
            if (raw instanceof List<?> list) {
                for (Object obj : list) {
                    if (obj instanceof Map<?, ?> rm) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> m = (Map<String, Object>) rm;
                        steps.add(new RecoveryMilestone(
                                "rm-" + UUID.randomUUID().toString().substring(0, 6),
                                JsonCodec.asString(m, "title", "Step"),
                                JsonCodec.asString(m, "timeframe", "Week 1"),
                                JsonCodec.asString(m, "description", ""),
                                false
                        ));
                    }
                }
            }
            p.replaceRecoveryRoadmap(steps);
            return Map.of("ok", true);
        }));

        server.createContext("/api/health-view/override", ex -> handlePostJson(ex, body -> {
            String pid = JsonCodec.asString(body, "patientId", "");
            HealthParamKey key = HealthParamKey.fromKey(JsonCodec.asString(body, "key", "systolicBP"));
            double nMin = JsonCodec.asDouble(body, "normalMin", 90);
            double nMax = JsonCodec.asDouble(body, "normalMax", 130);
            Double aLow = body.containsKey("amberLowMin") ? JsonCodec.asDouble(body, "amberLowMin", 80) : null;
            double aHigh = JsonCodec.asDouble(body, "amberHighMax", 160);
            ctx.getAddonState().getCustomRanges()
                    .computeIfAbsent(pid, k -> new EnumMap<>(HealthParamKey.class))
                    .put(key, new PatientRangeOverride(nMin, nMax, aLow, aHigh));
            return Map.of("ok", true);
        }));

        server.createContext("/api/alerts/state", ex -> handleJson(ex, () -> StateSerializer.serializeAddonState(ctx.getAddonState())));

        server.createContext("/api/alerts/settings", ex -> handlePostJson(ex, body -> {
            var s = ctx.getAddonState().getSettings();
            if (body.containsKey("mode")) s.setMode(MessagingMode.fromCode(JsonCodec.asString(body, "mode", "demo")));
            if (body.containsKey("providerEndpointFlag")) s.setProviderEndpointFlag(JsonCodec.asBoolean(body, "providerEndpointFlag", false));
            if (body.containsKey("fallbackToSms")) s.setFallbackToSms(JsonCodec.asBoolean(body, "fallbackToSms", true));
            if (body.containsKey("quietHoursEnabled")) s.setQuietHoursEnabled(JsonCodec.asBoolean(body, "quietHoursEnabled", true));
            if (body.get("rules") instanceof Map<?, ?> rm) {
                for (Map.Entry<?, ?> e : rm.entrySet()) {
                    s.setRuleEnabled(AlertTemplateId.fromCode(String.valueOf(e.getKey())), Boolean.TRUE.equals(e.getValue()));
                }
            }
            return Map.of("ok", true);
        }));

        server.createContext("/api/alerts/profile", ex -> handlePostJson(ex, body -> {
            String uid = JsonCodec.asString(body, "userId", "");
            UserMessagingProfile prof = ctx.getAddonState().getProfiles().get(uid);
            if (prof == null) throw new IllegalArgumentException("Profile not found.");
            if (body.containsKey("preferredLanguage")) prof.setPreferredLanguage(Language.fromCode(JsonCodec.asString(body, "preferredLanguage", "en")));
            if (body.containsKey("preferredChannel")) prof.setPreferredChannel(ChannelType.fromCode(JsonCodec.asString(body, "preferredChannel", "whatsapp")));
            if (body.containsKey("consentGiven")) prof.setConsentGiven(JsonCodec.asBoolean(body, "consentGiven", true));
            if (body.containsKey("phoneNumber")) prof.setPhoneNumber(JsonCodec.asString(body, "phoneNumber", prof.getPhoneNumber()));
            return Map.of("ok", true);
        }));

        server.createContext("/api/alerts/acknowledge", ex -> handlePostJson(ex, body -> {
            boolean ok = ctx.getMessagingService().acknowledgeLog(ctx.getAddonState(), JsonCodec.asString(body, "logId", ""));
            return Map.of("ok", ok);
        }));

        server.createContext("/api/alerts/clear", ex -> handlePostJson(ex, body -> {
            boolean ok = ctx.getMessagingService().clearLog(ctx.getAddonState(), JsonCodec.asString(body, "logId", ""));
            return Map.of("ok", ok);
        }));

        server.createContext("/api/donors/toggle-availability", ex -> handlePostJson(ex, body -> {
            String did = JsonCodec.asString(body, "donorId", "");
            BloodDonor donor = ctx.getDonorState().getDonors().stream()
                    .filter(d -> d.getId().equals(did)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Donor not found."));
            if (body.containsKey("availableNow")) donor.setAvailableNow(JsonCodec.asBoolean(body, "availableNow", true));
            if (body.containsKey("alertsPaused")) donor.setAlertsPaused(JsonCodec.asBoolean(body, "alertsPaused", false));
            return Map.of("ok", true, "donor", StateSerializer.serializeDonor(donor));
        }));

        server.createContext("/api/requests", ex -> handlePostJson(ex, body -> {
            String mobile = JsonCodec.asString(body, "requesterMobile", "");
            if (!ctx.getDonorService().canCreateRequestForMobile(
                    ctx.getDonorState().getRequests(), mobile, ctx.getDonationRules(), LocalDate.now(ZoneOffset.UTC))) {
                throw new IllegalArgumentException("Daily limit reached: max " + ctx.getDonationRules().getMaxOpenRequestsPerMobilePerDay() + " active requests per mobile per day.");
            }
            BloodRequest req = new BloodRequest(
                    "req-" + UUID.randomUUID().toString().substring(0, 6),
                    JsonCodec.asString(body, "patientName", "Patient"),
                    BloodGroup.fromLabel(JsonCodec.asString(body, "bloodGroupNeeded", "O+")),
                    JsonCodec.asString(body, "component", "whole_blood"),
                    JsonCodec.asInt(body, "unitsNeeded", 1),
                    RequestUrgency.fromCode(JsonCodec.asString(body, "urgency", "urgent")),
                    JsonCodec.asString(body, "hospitalName", "District Hospital"),
                    JsonCodec.asString(body, "city", "Bengaluru"),
                    JsonCodec.asString(body, "pinCode", "560001"),
                    JsonCodec.asString(body, "requesterName", "Family"),
                    mobile,
                    JsonCodec.asString(body, "relationship", "Relative"),
                    JsonCodec.asString(body, "note", ""),
                    JsonCodec.asString(body, "hospitalOrDoctorRef", ""),
                    JsonCodec.asBoolean(body, "hospitalVerified", false),
                    true,
                    RequestStatus.OPEN,
                    Instant.now().toString(),
                    Instant.now().plus(ctx.getDonationRules().getDefaultRequestExpiryHours(), ChronoUnit.HOURS).toString()
            );
            ctx.getDonorState().getRequests().add(0, req);
            return Map.of("ok", true, "request", StateSerializer.serializeBloodRequest(req));
        }));

        server.createContext("/api/requests/respond", ex -> handlePostJson(ex, body -> {
            String reqId = JsonCodec.asString(body, "requestId", "");
            String donorId = JsonCodec.asString(body, "donorId", "");
            BloodRequest req = ctx.getDonorState().getRequests().stream().filter(r -> r.getId().equals(reqId))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Request not found."));
            BloodDonor donor = ctx.getDonorState().getDonors().stream().filter(d -> d.getId().equals(donorId))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Donor not found."));
            int dist = ctx.getDonorService().estimateDistanceKm(req.getCity(), req.getPinCode(), donor.getCity(), donor.getPinCode());
            DonorResponse resp = new DonorResponse(
                    "dresp-" + UUID.randomUUID().toString().substring(0, 6),
                    donor.getId(), donor.getFirstName(), donor.getBloodGroup(), donor.getArea(),
                    donor.getMobile(), dist,
                    JsonCodec.asString(body, "confirmedTime", "Within 2 hours"),
                    JsonCodec.asString(body, "confirmedPlace", req.getHospitalName()),
                    Instant.now().toString(),
                    true
            );
            req.getConfirmedResponses().add(resp);
            req.setStatus(RequestStatus.DONOR_CONFIRMED);
            return Map.of("ok", true, "request", StateSerializer.serializeBloodRequest(req));
        }));

        server.createContext("/api/requests/fulfill", ex -> handlePostJson(ex, body -> {
            String reqId = JsonCodec.asString(body, "requestId", "");
            BloodRequest req = ctx.getDonorState().getRequests().stream().filter(r -> r.getId().equals(reqId))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Request not found."));
            req.setStatus(RequestStatus.FULFILLED);
            req.setCompletedAt(Instant.now().toString());
            return Map.of("ok", true);
        }));

        server.createContext("/api/organ-pledges", ex -> handlePostJson(ex, body -> {
            String fullName = JsonCodec.asString(body, "fullName", "");
            int age = JsonCodec.asInt(body, "age", 25);
            String city = JsonCodec.asString(body, "city", "");
            String mobile = JsonCodec.asString(body, "mobile", "");
            boolean allOrgans = JsonCodec.asBoolean(body, "allSuitableOrgans", true);
            List<String> organs = new ArrayList<>();
            if (body.get("organs") instanceof List<?> list) {
                for (Object o : list) organs.add(String.valueOf(o));
            }
            String kinName = JsonCodec.asString(body, "nextOfKinName", "");
            String kinRel = JsonCodec.asString(body, "nextOfKinRelationship", "");
            String kinMobile = JsonCodec.asString(body, "nextOfKinMobile", "");
            boolean famConf = JsonCodec.asBoolean(body, "familyInformedConfirmed", false);
            boolean consent = JsonCodec.asBoolean(body, "consentChecked", false);
            String sig = JsonCodec.asString(body, "typedSignature", "");
            String notes = JsonCodec.asString(body, "medicalNotes", "");

            List<String> errs = ctx.getDonorService().validateOrganPledge(
                    fullName, age, city, mobile, allOrgans, organs, kinName, kinRel, kinMobile, famConf, consent, sig, notes);
            if (!errs.isEmpty()) {
                throw new IllegalArgumentException(String.join(" ", errs));
            }
            String code = ctx.getDonorService().generatePledgeCode(ctx.getDonorState().getOrganPledges().size(), Instant.now());
            String nowIso = Instant.now().toString();
            OrganPledge pledge = new OrganPledge(
                    "pledge-" + UUID.randomUUID().toString().substring(0, 6),
                    code, fullName, age, JsonCodec.asString(body, "sex", "other"),
                    BloodGroup.fromLabel(JsonCodec.asString(body, "bloodGroup", "O+")),
                    city, mobile, JsonCodec.asString(body, "email", ""),
                    Language.fromCode(JsonCodec.asString(body, "preferredLanguage", "en")),
                    JsonCodec.asString(body, "pledgeType", "after_death"),
                    allOrgans, organs, List.of(), notes, kinName, kinRel, kinMobile,
                    famConf, consent, sig, LocalDate.now().toString(), "active", nowIso, nowIso
            );
            ctx.getDonorState().getOrganPledges().add(0, pledge);
            return Map.of("ok", true, "pledge", StateSerializer.serializeOrganPledge(pledge));
        }));

        server.createContext("/api/organ-pledges/withdraw", ex -> handlePostJson(ex, body -> {
            String pid = JsonCodec.asString(body, "pledgeId", "");
            OrganPledge pledge = ctx.getDonorState().getOrganPledges().stream().filter(p -> p.getId().equals(pid))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Pledge not found."));
            pledge.withdraw(Instant.now().toString());
            return Map.of("ok", true);
        }));

        server.createContext("/api/reset", ex -> handlePostJson(ex, body -> {
            ctx.resetAllSeedData();
            return Map.of("ok", true);
        }));

        // Static Frontend / Fallback SPA handler
        server.createContext("/", this::handleStaticOrSpa);

        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public int getBoundPort() {
        return server != null ? server.getAddress().getPort() : port;
    }

    private void handleSendAlertEndpoint(HttpExchange ex) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            sendCorsEmpty(ex);
            return;
        }
        try {
            Map<String, Object> body = readJsonBody(ex);
            String to = JsonCodec.asString(body, "to", "");
            String channel = JsonCodec.asString(body, "channel", "");
            String message = JsonCodec.asString(body, "message", "");
            String templateId = JsonCodec.asString(body, "templateId", "");
            if (to.isBlank() || channel.isBlank() || message.isBlank()) {
                sendJson(ex, 400, Map.of("ok", false, "error", "Missing required fields: to, channel, message."));
                return;
            }

            NotificationChannel.DispatchResponse resp = ctx.getMessagingService().dispatchRawProviderAlert(
                    to, ChannelType.fromCode(channel), message, templateId);
            int code = resp.ok() ? 200 : (resp.configured() ? 502 : 501);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("ok", resp.ok());
            out.put("provider", resp.provider());
            out.put("configured", resp.configured());
            if (resp.error() != null) out.put("error", resp.error());
            if (resp.status() != null) out.put("status", resp.status());
            sendJson(ex, code, out);
        } catch (Exception err) {
            sendJson(ex, 500, Map.of("ok", false, "error", err.getMessage() != null ? err.getMessage() : "Server error"));
        }
    }

    private void handleStaticOrSpa(HttpExchange ex) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            sendCorsEmpty(ex);
            return;
        }
        String reqPath = ex.getRequestURI().getPath();
        if (reqPath == null || reqPath.isEmpty() || "/".equals(reqPath)) {
            reqPath = "/index.html";
        }
        Path webRoot = Path.of("web").toAbsolutePath().normalize();
        if (!Files.isDirectory(webRoot)) {
            webRoot = Path.of("dist").toAbsolutePath().normalize();
        }
        if (Files.isDirectory(webRoot)) {
            Path target = webRoot.resolve(reqPath.substring(1)).normalize();
            if (!target.startsWith(webRoot) || !Files.isRegularFile(target)) {
                target = webRoot.resolve("index.html");
            }
            if (Files.isRegularFile(target)) {
                byte[] bytes = Files.readAllBytes(target);
                Headers h = ex.getResponseHeaders();
                h.set("Content-Type", guessMimeType(target.toString()));
                ex.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = ex.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            }
        }

        String html = """
                <!doctype html>
                <html lang="en">
                <head><meta charset="utf-8"><title>MediBridge Java Backend</title>
                <style>body{font-family:system-ui,sans-serif;max-width:720px;margin:48px auto;padding:0 20px;color:#0f172a;line-height:1.6}
                code{background:#f1f5f9;padding:2px 6px;border-radius:4px}.badge{display:inline-block;background:#0f766e;color:#fff;padding:4px 10px;border-radius:99px;font-size:12px}</style>
                </head>
                <body>
                <span class="badge">Java OOP Server Active</span>
                <h1>MediBridge Java Backend (Port %d)</h1>
                <p>The Java OOP REST API server is running. All clinical, messaging, donor hub, and Gemini AI endpoints are live.</p>
                <ul>
                  <li><a href="/api/health">/api/health</a> — Server &amp; API key status</li>
                  <li><a href="/api/state">/api/state</a> — Full clinical seed state (Doctors, CHW, Patients, Appointments, Orders)</li>
                  <li><a href="/api/donors">/api/donors</a> — Emergency Blood &amp; Organ Donor Hub state</li>
                  <li><a href="/api/health-view?patientId=pat-1">/api/health-view?patientId=pat-1</a> — Simple Health View evaluation</li>
                </ul>
                <p>To serve the React web UI directly from Java: run <code>npm install && npm run build</code> to generate <code>dist/</code>, or run <code>npm run dev:ui</code> alongside this Java server.</p>
                </body></html>
                """.formatted(port);
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    @FunctionalInterface
    interface JsonSupplier {
        Object get() throws Exception;
    }

    @FunctionalInterface
    interface PostJsonHandler {
        Object handle(Map<String, Object> body) throws Exception;
    }

    private void handleJson(HttpExchange ex, JsonSupplier supplier) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            sendCorsEmpty(ex);
            return;
        }
        try {
            sendJson(ex, 200, supplier.get());
        } catch (IllegalArgumentException iae) {
            sendJson(ex, 400, Map.of("error", iae.getMessage()));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", e.getMessage() != null ? e.getMessage() : "Internal server error"));
        }
    }

    private void handlePostJson(HttpExchange ex, PostJsonHandler handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            sendCorsEmpty(ex);
            return;
        }
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, Map.of("error", "Method not allowed. Use POST."));
            return;
        }
        try {
            Map<String, Object> body = readJsonBody(ex);
            sendJson(ex, 200, handler.handle(body));
        } catch (IllegalArgumentException iae) {
            sendJson(ex, 400, Map.of("error", iae.getMessage()));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", e.getMessage() != null ? e.getMessage() : "Internal server error"));
        }
    }

    private Map<String, Object> readJsonBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            String raw = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return JsonCodec.parseObject(raw);
        }
    }

    private void sendCorsEmpty(HttpExchange ex) throws IOException {
        addCorsHeaders(ex.getResponseHeaders());
        ex.sendResponseHeaders(204, -1);
    }

    private void sendJson(HttpExchange ex, int status, Object payload) throws IOException {
        addCorsHeaders(ex.getResponseHeaders());
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = JsonCodec.stringify(payload).getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void addCorsHeaders(Headers h) {
        h.set("Access-Control-Allow-Origin", "*");
        h.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        h.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static Map<String, String> queryParams(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                map.put(pair.substring(0, idx), pair.substring(idx + 1));
            }
        }
        return map;
    }

    private static String guessMimeType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".js") || path.endsWith(".mjs")) return "application/javascript; charset=utf-8";
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".json") || path.endsWith(".webmanifest")) return "application/json; charset=utf-8";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }
}
