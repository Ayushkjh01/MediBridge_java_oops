package com.medibridge.service;

import com.medibridge.model.enums.HealthParamKey;
import com.medibridge.model.enums.HealthStatusLevel;
import com.medibridge.model.enums.Language;
import com.medibridge.model.health.EvaluatedHealthParam;
import com.medibridge.model.health.SimpleExplanation;
import com.medibridge.model.users.Patient;
import com.medibridge.repository.StateSerializer;
import com.medibridge.util.EnvLoader;
import com.medibridge.util.JsonCodec;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Google Gemini REST API client built with JDK java.net.http.HttpClient,
 * with graceful deterministic fallbacks when GEMINI_API_KEY is not configured or offline.
 */
public class GeminiAiClient implements AiService {
    private static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private final HttpClient httpClient;
    private final HealthParameterEvaluator evaluator;

    public GeminiAiClient(HealthParameterEvaluator evaluator) {
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        this.evaluator = evaluator;
    }

    @Override
    public boolean isConfigured() {
        String key = EnvLoader.get("GEMINI_API_KEY");
        return key != null && !key.isBlank() && !"MY_GEMINI_API_KEY".equals(key);
    }

    private String getModel() {
        return EnvLoader.getOrDefault("GEMINI_MODEL", DEFAULT_MODEL);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callGeminiJson(String prompt, String imageBase64, String imageMimeType) {
        String apiKey = EnvLoader.get("GEMINI_API_KEY");
        if (!isConfigured()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured in environment secrets.");
        }

        List<Map<String, Object>> parts = new ArrayList<>();
        if (imageBase64 != null && !imageBase64.isBlank()) {
            parts.add(Map.of("inlineData", Map.of(
                    "mimeType", imageMimeType != null && !imageMimeType.isBlank() ? imageMimeType : "image/jpeg",
                    "data", imageBase64
            )));
        }
        parts.add(Map.of("text", prompt));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("contents", List.of(Map.of("role", "user", "parts", parts)));
        payload.put("generationConfig", Map.of("responseMimeType", "application/json"));

        boolean forceVertex = "true".equalsIgnoreCase(EnvLoader.get("GEMINI_USE_VERTEX"));
        String primaryModel = getModel();
        List<String> candidateModels = new ArrayList<>();
        candidateModels.add(primaryModel);
        for (String fb : List.of("gemini-3.1-flash-lite", "gemini-flash-lite-latest", "gemini-3.1-flash-lite-preview", "gemini-3.5-flash-lite")) {
            if (!fb.equalsIgnoreCase(primaryModel) && !candidateModels.contains(fb)) {
                candidateModels.add(fb);
            }
        }

        RuntimeException lastError = null;
        for (int attempt = 0; attempt < candidateModels.size(); attempt++) {
            String model = candidateModels.get(attempt);
            String url = forceVertex
                    ? "https://aiplatform.googleapis.com/v1/publishers/google/models/" + model + ":generateContent"
                    : "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent";
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(60))
                        .header("Content-Type", "application/json")
                        .header("x-goog-api-key", apiKey)
                        .header("User-Agent", "medibridge-java")
                        .POST(HttpRequest.BodyPublishers.ofString(JsonCodec.stringify(payload)))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                int code = response.statusCode();
                if (code == 503 || code == 429 || code == 404) {
                    lastError = new RuntimeException("Gemini API error HTTP " + code + ": " + response.body());
                    Thread.sleep(700L);
                    continue;
                }
                if (code < 200 || code >= 300) {
                    throw new RuntimeException("Gemini API error HTTP " + code + ": " + response.body());
                }

                Map<String, Object> root = JsonCodec.parseObject(response.body());
                List<Object> candidates = (List<Object>) root.get("candidates");
                if (candidates == null || candidates.isEmpty()) {
                    throw new RuntimeException("No candidates returned from Gemini API.");
                }
                Map<String, Object> cand0 = (Map<String, Object>) candidates.get(0);
                Map<String, Object> content = (Map<String, Object>) cand0.get("content");
                List<Object> respParts = (List<Object>) content.get("parts");
                Map<String, Object> part0 = (Map<String, Object>) respParts.get(0);
                String text = String.valueOf(part0.get("text")).trim();
                if (text.startsWith("```")) {
                    text = text.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "").trim();
                }
                return JsonCodec.parseObject(text);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted calling Gemini API", ie);
            } catch (RuntimeException re) {
                if (attempt + 1 < candidateModels.size() && re.getMessage() != null
                        && (re.getMessage().contains("503") || re.getMessage().contains("429"))) {
                    lastError = re;
                    continue;
                }
                throw re;
            } catch (Exception ex) {
                lastError = new RuntimeException("Failed calling Gemini API: " + ex.getMessage(), ex);
            }
        }
        throw lastError != null ? lastError : new RuntimeException("Gemini API failed after retries.");
    }

    @Override
    public PatientSummaryResult summarisePatient(Patient patient, Language language) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("patientName", patient.getName());
        body.put("age", patient.getAge());
        body.put("diagnosis", patient.getDiagnosis());
        body.put("chronicConditions", patient.getChronicConditions());
        body.put("language", language.getCode());
        body.put("vitalsHistory", StateSerializer.serializeVitalsList(patient.getVitalsHistory()));
        body.put("medications", StateSerializer.serializeMedicationsList(patient.getMedications()));
        body.put("checkIns", StateSerializer.serializeCheckInsList(patient.getCheckIns()));
        body.put("records", StateSerializer.serializeRecordsList(patient.getRecords()));

        Map<String, Object> res = summarisePatientRaw(body);
        return new PatientSummaryResult(
                JsonCodec.asString(res, "summary", ""),
                JsonCodec.asString(res, "trendFlag", "stable"),
                toStringList(res.get("keyRisks")),
                toStringList(res.get("nextActions")),
                isConfigured()
        );
    }

    @Override
    public Map<String, Object> summarisePatientRaw(Map<String, Object> reqBody) {
        String patientName = JsonCodec.asString(reqBody, "patientName", "");
        String diagnosis = JsonCodec.asString(reqBody, "diagnosis", "");
        if (patientName.isBlank() || diagnosis.isBlank()) {
            throw new IllegalArgumentException("Missing patient details for summary.");
        }
        Language lang = Language.fromCode(JsonCodec.asString(reqBody, "language", "en"));

        if (!isConfigured()) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("summary", patientName + " is being monitored for " + diagnosis
                    + ". Local clinical review generated without Gemini API key (configure GEMINI_API_KEY for live AI summaries).");
            fallback.put("trendFlag", "stable");
            fallback.put("keyRisks", List.of("Review latest vitals trend", "Verify medication adherence"));
            fallback.put("nextActions", List.of("Schedule routine check-in", "Confirm home readings"));
            return fallback;
        }

        int age = JsonCodec.asInt(reqBody, "age", 50);
        String prompt = String.join("\n",
                "You are a clinical decision-support assistant for a hospital doctor reviewing a remote patient.",
                "Respond in " + lang.getPromptName() + ".",
                "Patient: " + patientName + ", Age " + age + ". Diagnosis: " + diagnosis + ". Chronic conditions: " + reqBody.get("chronicConditions") + ".",
                "Recent Vitals: " + JsonCodec.stringify(reqBody.get("vitalsHistory")),
                "Medications & Adherence: " + JsonCodec.stringify(reqBody.get("medications")),
                "Recent Daily Check-ins: " + JsonCodec.stringify(reqBody.get("checkIns")),
                "Shared Medical Records: " + JsonCodec.stringify(reqBody.get("records")),
                "Return JSON with keys: \"summary\" (3-4 sentences), \"trendFlag\" (\"worsening\"|\"stable\"|\"improving\"), \"keyRisks\" (string array of 2-3 items), \"nextActions\" (string array of 2-3 items)."
        );
        return callGeminiJson(prompt, null, null);
    }

    @Override
    @SuppressWarnings("unchecked")
    public DecodedPrescriptionResult decodePrescription(String textNote, String imageBase64,
                                                          String imageMimeType, Language targetLanguage) {
        if ((textNote == null || textNote.isBlank()) && (imageBase64 == null || imageBase64.isBlank())) {
            throw new IllegalArgumentException("Please paste prescription text or upload an image.");
        }
        Language lang = targetLanguage != null ? targetLanguage : Language.EN;

        if (!isConfigured()) {
            return decodeOfflineFallback(textNote, imageBase64 != null && !imageBase64.isBlank());
        }

        String instruction = String.join("\n",
                "You are helping a rural or elderly patient understand a doctor's handwritten or typed prescription.",
                "Carefully read ALL sections: chief complaints / symptoms / diagnosis (C/O, Dx), advised tests or physiotherapy (Adv), and every prescribed medicine (Rx, Tab, Cap, Syp, dosage schedules like 1+0+1, OD, BD, TDS, before/after food, duration).",
                "Translate and explain everything in " + lang.getPromptName() + " using warm, plain, everyday language avoiding jargon.",
                "Return JSON with keys:",
                "- \"patientIssue\" (string: clear plain-language summary of what issue/symptoms/condition the patient has based on the prescription, or \"Not explicitly written on prescription\" if absent),",
                "- \"plainExplanation\" (string: 2-3 simple sentences explaining the overall treatment plan),",
                "- \"medicines\" (array of {name, dose, timing (morning|afternoon|evening|night), timingDetail, durationDays}),",
                "- \"advisedTestsAndCare\" (string array of any advised tests, scans like X-Ray/MRI, supports, physiotherapy, or exercises),",
                "- \"precautions\" (string array of 2-3 simple safety precautions).",
                (textNote != null && !textNote.isBlank()) ? "Prescription / Doctor Note text:\n" + textNote : "Read the attached prescription image carefully."
        );

        Map<String, Object> parsed = callGeminiJson(instruction, imageBase64, imageMimeType);
        List<DecodedMedicine> meds = new ArrayList<>();
        Object rawMeds = parsed.get("medicines");
        if (rawMeds instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> rawMap) {
                    Map<String, Object> m = (Map<String, Object>) rawMap;
                    meds.add(new DecodedMedicine(
                            JsonCodec.asString(m, "name", "Medicine"),
                            JsonCodec.asString(m, "dose", "As directed"),
                            JsonCodec.asString(m, "timing", "morning"),
                            JsonCodec.asString(m, "timingDetail", "After food"),
                            JsonCodec.asInt(m, "durationDays", 7)
                    ));
                }
            }
        }
        return new DecodedPrescriptionResult(
                JsonCodec.asString(parsed, "patientIssue", "Not specified on prescription"),
                JsonCodec.asString(parsed, "plainExplanation", ""),
                meds,
                toStringList(parsed.get("advisedTestsAndCare")),
                toStringList(parsed.get("precautions")),
                true,
                null
        );
    }

    private DecodedPrescriptionResult decodeOfflineFallback(String textNote, boolean hasImage) {
        if (hasImage && (textNote == null || textNote.isBlank())) {
            return new DecodedPrescriptionResult(
                    "Unable to read image offline — live Gemini AI key is not configured on the server.",
                    "Prescription image OCR requires a live GEMINI_API_KEY in server environment variables (.env or Render Environment).",
                    List.of(),
                    List.of(),
                    List.of("Add a valid GEMINI_API_KEY to enable handwritten prescription image decoding.", "Or type/paste the prescription text in the box above."),
                    false,
                    "GEMINI_API_KEY is not configured on this server, so uploaded images cannot be read by AI yet."
            );
        }

        String text = textNote == null ? "" : textNote.trim();
        List<DecodedMedicine> parsedMeds = new ArrayList<>();
        String[] lines = text.split("[\\r\\n,;]+");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) continue;
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(?i)(?:Tab\\.?|Cap\\.?|Syp\\.?|Inj\\.?)?\\s*([A-Za-z][A-Za-z0-9+\\-\\s]{1,28}?)\\s+(\\d+(?:\\.\\d+)?\\s*(?:mg|mcg|ml|g))?(?:\\s+(OD|BD|TDS|HS|1\\+0\\+1|1\\+1\\+1|0\\+1\\+0|0\\+0\\+1))?.*")
                    .matcher(line);
            if (m.matches()) {
                String name = m.group(1).trim();
                String dose = m.group(2) != null ? m.group(2).trim() : "As directed";
                String freq = m.group(3) != null ? m.group(3).toUpperCase(Locale.ROOT) : "OD";
                String timing = (freq.contains("HS") || freq.equals("0+0+1")) ? "night"
                        : (freq.equals("0+1+0") ? "afternoon" : "morning");
                String detail = switch (freq) {
                    case "BD", "1+0+1" -> "Twice daily (morning & night)";
                    case "TDS", "1+1+1" -> "Three times a day after meals";
                    case "0+1+0" -> "Afternoon with food";
                    case "HS", "0+0+1" -> "At night / bedtime";
                    default -> "Once daily after breakfast";
                };
                int days = 7;
                java.util.regex.Matcher dm = java.util.regex.Pattern.compile("(?i)(\\d+)\\s*(?:days?|d)\\b").matcher(line);
                if (dm.find()) {
                    days = Integer.parseInt(dm.group(1));
                }
                parsedMeds.add(new DecodedMedicine(name, dose, timing, detail, days));
            }
        }
        if (parsedMeds.isEmpty()) {
            parsedMeds.add(new DecodedMedicine("Prescribed Medicine", "As directed", "morning", "Follow doctor's timing", 7));
        }

        return new DecodedPrescriptionResult(
                "Extracted from pasted clinical note (Offline Mode)",
                "Offline text summary: Follow the extracted schedule below and confirm exact dosages with your doctor or pharmacist.",
                parsedMeds,
                List.of(),
                List.of("Do not skip doses without asking your doctor.", "Configure GEMINI_API_KEY for full AI translation and image decoding."),
                false,
                hasImage ? "GEMINI_API_KEY is not configured; only pasted text was parsed." : null
        );
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<RoadmapStep> generateRecoveryRoadmap(String patientName, int age, String diagnosis,
                                                     String doctorNotes, Language targetLanguage) {
        if (diagnosis == null || diagnosis.isBlank()) {
            throw new IllegalArgumentException("Diagnosis is required to generate a recovery roadmap.");
        }
        Language lang = targetLanguage != null ? targetLanguage : Language.EN;

        if (!isConfigured()) {
            return List.of(
                    new RoadmapStep("Daily Vitals & Medicine Routine", "Week 1", "Log BP/sugar and take all scheduled doses on time."),
                    new RoadmapStep("Gentle Activity & Diet", "Week 2", "Walk 15-20 minutes daily and follow low-salt/low-sugar home meals."),
                    new RoadmapStep("Mid-Course Check-in", "Week 4", "Share progress with your doctor or village health coordinator."),
                    new RoadmapStep("Follow-up Lab Review", "Week 8", "Complete ordered lab tests before clinic follow-up.")
            );
        }

        String prompt = String.join("\n",
                "Create a practical 4-step recovery roadmap for patient " + (patientName != null ? patientName : "Patient") + " (age " + age + ").",
                "Diagnosis: " + diagnosis + ".",
                "Doctor notes: " + (doctorNotes != null ? doctorNotes : "Follow prescribed medicines and daily check-ins."),
                "Respond in " + lang.getPromptName() + " with JSON {\"milestones\": [{\"title\", \"timeframe\", \"description\"}]}."
        );
        Map<String, Object> parsed = callGeminiJson(prompt, null, null);
        List<RoadmapStep> steps = new ArrayList<>();
        Object raw = parsed.get("milestones");
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> rm) {
                    Map<String, Object> m = (Map<String, Object>) rm;
                    steps.add(new RoadmapStep(
                            JsonCodec.asString(m, "title", "Step"),
                            JsonCodec.asString(m, "timeframe", "Week 1"),
                            JsonCodec.asString(m, "description", "")
                    ));
                }
            }
        }
        return steps;
    }

    @Override
    public SimpleExplanation explainHealthParameter(EvaluatedHealthParam param, Language targetLanguage) {
        Language lang = targetLanguage != null ? targetLanguage : Language.EN;
        if (!isConfigured()) {
            return evaluator.getOfflineFallbackExplanation(param, lang);
        }

        String statusGuidance = switch (param.getStatus()) {
            case GREEN -> "Normal / Looks good (reassuring)";
            case AMBER -> "Keep an eye on this (slightly outside normal, calm advice)";
            case RED -> "Talk to your doctor soon (needs prompt medical review; tell them to call doctor or 108 if unwell)";
        };

        String prompt = String.join("\n",
                "You are explaining a medical reading to an elderly or rural patient at a Class 6 reading level.",
                "Respond strictly in " + lang.getPromptName() + ". Use warm, everyday words with zero medical jargon.",
                "Parameter: " + param.getMedicalName(),
                "Patient value: " + param.getDisplayValue(),
                "Pre-computed status (DO NOT change this status): " + param.getStatus().name() + " — " + statusGuidance,
                "Normal range in plain words: " + param.getRange().getPlainNormalRange(),
                "Return JSON with: \"oneLiner\" (1 short sentence), \"whatItMeans\" (2-3 short sentences), and \"whatToDo\" (array of 2-3 short practical actions)."
        );

        try {
            Map<String, Object> parsed = callGeminiJson(prompt, null, null);
            return new SimpleExplanation(
                    JsonCodec.asString(parsed, "oneLiner", ""),
                    JsonCodec.asString(parsed, "whatItMeans", ""),
                    toStringList(parsed.get("whatToDo")),
                    true
            );
        } catch (Exception ex) {
            return evaluator.getOfflineFallbackExplanation(param, lang);
        }
    }

    public Map<String, Object> explainHealthParameterRaw(Map<String, Object> reqBody) {
        if (!isConfigured()) {
            return Map.of("fallback", true, "configured", false);
        }
        String medicalName = JsonCodec.asString(reqBody, "medicalName", "");
        String displayValue = JsonCodec.asString(reqBody, "displayValue", "");
        String statusCode = JsonCodec.asString(reqBody, "status", "");
        String plainRange = JsonCodec.asString(reqBody, "plainNormalRange", "");
        Language lang = Language.fromCode(JsonCodec.asString(reqBody, "targetLanguage", "en"));
        if (medicalName.isBlank() || displayValue.isBlank() || statusCode.isBlank()) {
            throw new IllegalArgumentException("Missing parameter details for simple explanation.");
        }

        HealthStatusLevel status = HealthStatusLevel.fromCode(statusCode);
        String statusGuidance = switch (status) {
            case GREEN -> "Normal / Looks good (reassuring)";
            case AMBER -> "Keep an eye on this (slightly outside normal, calm advice)";
            case RED -> "Talk to your doctor soon (needs prompt medical review; tell them to call doctor or 108 if unwell)";
        };

        String prompt = String.join("\n",
                "You are explaining a medical reading to an elderly or rural patient at a Class 6 reading level.",
                "Respond strictly in " + lang.getPromptName() + ". Use warm, everyday words with zero medical jargon.",
                "Parameter: " + medicalName,
                "Patient value: " + displayValue,
                "Pre-computed status (DO NOT change this status): " + status.name() + " — " + statusGuidance,
                "Normal range in plain words: " + plainRange,
                "Return JSON with: \"oneLiner\", \"whatItMeans\", and \"whatToDo\" (string array)."
        );
        return callGeminiJson(prompt, null, null);
    }

    @Override
    public String draftAlertMessage(String patientName, String doctorName, String reason,
                                    String channel, Language targetLanguage) {
        if (patientName == null || patientName.isBlank() || reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Patient name and reason are required to draft an alert.");
        }
        Language lang = targetLanguage != null ? targetLanguage : Language.EN;
        if (!isConfigured()) {
            return "Hi " + patientName + ", update from " + (doctorName != null ? doctorName : "your doctor") + ": " + reason;
        }
        String prompt = String.join("\n",
                "Draft a short, friendly, reassuring " + channel.toUpperCase(Locale.ROOT) + " health message for patient " + patientName + " from " + (doctorName != null ? doctorName : "their doctor") + ".",
                "Write strictly in " + lang.getPromptName() + ".",
                "Context: " + reason,
                "Keep it under 280 characters, plain language, warm tone, and avoid sharing unnecessary sensitive details.",
                "Return JSON: {\"messageText\": \"...\"}"
        );
        Map<String, Object> parsed = callGeminiJson(prompt, null, null);
        return JsonCodec.asString(parsed, "messageText", "");
    }

    private static List<String> toStringList(Object obj) {
        List<String> out = new ArrayList<>();
        if (obj instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) out.add(String.valueOf(item));
            }
        }
        return out;
    }
}
