package com.medibridge.service;

import com.medibridge.model.enums.Language;
import com.medibridge.model.health.EvaluatedHealthParam;
import com.medibridge.model.health.SimpleExplanation;
import com.medibridge.model.users.Patient;

import java.util.List;
import java.util.Map;

/**
 * Abstraction for AI-powered decision support & plain-language translation.
 * Note: AI explains, summarizes, and drafts; it never diagnoses.
 */
public interface AiService {
    record PatientSummaryResult(String summary, String trendFlag, List<String> keyRisks, List<String> nextActions, boolean fromAi) {}

    record DecodedMedicine(String name, String dose, String timing, String timingDetail, int durationDays) {}

    record DecodedPrescriptionResult(
            String patientIssue,
            String plainExplanation,
            List<DecodedMedicine> medicines,
            List<String> advisedTestsAndCare,
            List<String> precautions,
            boolean fromAi,
            String warning
    ) {}

    record RoadmapStep(String title, String timeframe, String description) {}

    boolean isConfigured();

    PatientSummaryResult summarisePatient(Patient patient, Language language);

    DecodedPrescriptionResult decodePrescription(String textNote, String imageBase64, String imageMimeType, Language targetLanguage);

    List<RoadmapStep> generateRecoveryRoadmap(String patientName, int age, String diagnosis, String doctorNotes, Language targetLanguage);

    SimpleExplanation explainHealthParameter(EvaluatedHealthParam param, Language targetLanguage);

    String draftAlertMessage(String patientName, String doctorName, String reason, String channel, Language targetLanguage);

    Map<String, Object> summarisePatientRaw(Map<String, Object> requestBody);
}
