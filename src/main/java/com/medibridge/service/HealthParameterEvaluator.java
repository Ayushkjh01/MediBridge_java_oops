package com.medibridge.service;

import com.medibridge.model.clinical.MedicalRecord;
import com.medibridge.model.clinical.VitalReading;
import com.medibridge.model.enums.HealthParamKey;
import com.medibridge.model.enums.HealthStatusLevel;
import com.medibridge.model.enums.Language;
import com.medibridge.model.health.EvaluatedHealthParam;
import com.medibridge.model.health.PatientRangeOverride;
import com.medibridge.model.health.ReferenceRange;
import com.medibridge.model.health.SimpleExplanation;
import com.medibridge.model.users.Patient;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic Simple Health View evaluator and multilingual plain-language explainer.
 * Status colours (Green / Amber / Red) are strictly computed from reference ranges, never AI.
 */
public class HealthParameterEvaluator {

    private static final Map<HealthParamKey, ReferenceRange> REFERENCE_RANGES = new EnumMap<>(HealthParamKey.class);
    private static final Map<HealthParamKey, Map<Language, String>> SIMPLE_NAMES = new EnumMap<>(HealthParamKey.class);

    static {
        registerRange(new ReferenceRange(HealthParamKey.SYSTOLIC_BP, "Blood Pressure (BP) — Systolic (Top)", "mmHg", 70, 210, 90, 129, 85.0, 159, "90 to 129 mmHg (top number)", "vitals"));
        registerRange(new ReferenceRange(HealthParamKey.DIASTOLIC_BP, "Blood Pressure (BP) — Diastolic (Bottom)", "mmHg", 45, 130, 60, 84, 55.0, 99, "60 to 84 mmHg (bottom number)", "vitals"));
        registerRange(new ReferenceRange(HealthParamKey.FASTING_SUGAR, "Fasting Blood Sugar", "mg/dL", 50, 340, 70, 130, 65.0, 199, "70 to 130 mg/dL before food", "vitals"));
        registerRange(new ReferenceRange(HealthParamKey.POST_MEAL_SUGAR, "Post-Meal Blood Sugar (PP)", "mg/dL", 60, 360, 80, 159, 70.0, 220, "Under 160 mg/dL after a meal", "labs"));
        registerRange(new ReferenceRange(HealthParamKey.HBA1C, "HbA1c (3-Month Sugar Average)", "%", 4, 13, 4.0, 6.4, 3.8, 7.9, "Below 6.5% (3-month sugar average)", "labs"));
        registerRange(new ReferenceRange(HealthParamKey.HEART_RATE, "Heart Rate (Pulse)", "bpm", 40, 150, 60, 100, 50.0, 115, "60 to 100 beats per minute", "vitals"));
        registerRange(new ReferenceRange(HealthParamKey.TEMPERATURE_F, "Body Temperature", "°F", 95, 105, 97.0, 99.2, 96.0, 101.4, "97.0 to 99.2 °F", "vitals"));
        registerRange(new ReferenceRange(HealthParamKey.SPO2, "SpO2 (Blood Oxygen)", "%", 80, 100, 95, 100, 92.0, 100, "95% to 100% oxygen in blood", "vitals"));
        registerRange(new ReferenceRange(HealthParamKey.BMI, "Weight / BMI", "kg/m²", 14, 40, 18.5, 24.9, 17.0, 29.9, "18.5 to 24.9 kg/m²", "vitals"));
        registerRange(new ReferenceRange(HealthParamKey.CHOLESTEROL, "LDL Cholesterol", "mg/dL", 40, 240, 40, 100, 35.0, 139, "Below 100 mg/dL", "labs"));
        registerRange(new ReferenceRange(HealthParamKey.HEMOGLOBIN, "Haemoglobin (Hb)", "g/dL", 6, 18, 12.0, 17.0, 9.5, 18.0, "12.0 to 17.0 g/dL", "labs"));
        registerRange(new ReferenceRange(HealthParamKey.CREATININE, "Serum Creatinine (Kidney)", "mg/dL", 0.4, 3.5, 0.6, 1.2, 0.5, 1.7, "0.6 to 1.2 mg/dL", "labs"));

        registerNames(HealthParamKey.SYSTOLIC_BP, "blood pressure", "रक्तचाप (BP)", "ರಕ್ತದೊತ್ತಡ (BP)", "இரத்த அழுத்தம் (BP)", "రక్తపోటు (BP)");
        registerNames(HealthParamKey.DIASTOLIC_BP, "lower blood pressure", "निचला रक्तचाप", "ಕೆಳಗಿನ ರಕ್ತದೊತ್ತಡ", "கீழ் இரத்த அழுத்தம்", "క్రింది రక్తపోటు");
        registerNames(HealthParamKey.FASTING_SUGAR, "blood sugar", "ब्लड शुगर", "ರಕ್ತದ ಸಕ್ಕರೆ", "இரத்த சர்க்கரை", "రక్తంలో చక్కెర");
        registerNames(HealthParamKey.POST_MEAL_SUGAR, "after-meal blood sugar", "खाने के बाद का शुगर", "ಊಟದ ನಂತರದ ಸಕ್ಕರೆ", "சாப்பிட்ட பின் சர்க்கரை", "భోజనం తర్వాత చక్కెర");
        registerNames(HealthParamKey.HBA1C, "3-month sugar average (HbA1c)", "3 महीने का औसत शुगर (HbA1c)", "3 ತಿಂಗಳ ಸಕ್ಕರೆ ಸರಾಸರಿ (HbA1c)", "3 மாத சர்க்கரை சராசரி (HbA1c)", "3 నెలల చక్కెర సగటు (HbA1c)");
        registerNames(HealthParamKey.HEART_RATE, "heart beat rate", "दिल की धड़कन", "ಹೃದಯ ಬಡಿತ", "இதயத் துடிப்பு", "గుండె స్పందన రేటు");
        registerNames(HealthParamKey.TEMPERATURE_F, "body temperature", "शरीर का तापमान", "ದೇಹದ ಉಷ್ಣತೆ", "உடல் வெப்பநிலை", "శరీర ఉష్ణోగ్రత");
        registerNames(HealthParamKey.SPO2, "blood oxygen level (SpO2)", "रक्त में ऑक्सीजन (SpO2)", "ರಕ್ತದ ಆಮ್ಲಜನಕ (SpO2)", "இரத்த ஆக்சிஜன் அளவு (SpO2)", "రక్త ఆక్సిజన్ స్థాయి (SpO2)");
        registerNames(HealthParamKey.BMI, "body weight score (BMI)", "वज़न और BMI", "ದೇಹದ ತೂಕ (BMI)", "உடல் எடை அளவு (BMI)", "శరీర బరువు (BMI)");
        registerNames(HealthParamKey.CHOLESTEROL, "cholesterol (blood fat)", "कोलेस्ट्रॉल", "ಕೊಲೆಸ್ಟರಾಲ್", "கொழுப்பு அளவு (கொலஸ்ட்ரால்)", "కొలెస్ట్రాల్");
        registerNames(HealthParamKey.HEMOGLOBIN, "blood strength (Haemoglobin)", "खून की मात्रा (हीमोग्लोबिन)", "ರಕ್ತದ ಶಕ್ತಿ (ಹಿಮೋಗ್ಲೋಬಿನ್)", "இரத்த அளவு (ஹீமோகுளோபின்)", "రక్త బలం (హిమోగ్లోబిన్)");
        registerNames(HealthParamKey.CREATININE, "kidney filter test (Creatinine)", "किडनी जांच (क्रिएटिनिन)", "ಕಿಡ್ನಿ ಪರೀಕ್ಷೆ (ಕ್ರಿಯೇಟಿನಿನ್)", "சிறுநீரக பரிசோதனை (கிரியேட்டினின்)", "కిడ్నీ పరీక్ష (క్రియాటినిన్)");
    }

    private static void registerRange(ReferenceRange range) {
        REFERENCE_RANGES.put(range.getKey(), range);
    }

    private static void registerNames(HealthParamKey key, String en, String hi, String kn, String ta, String te) {
        Map<Language, String> map = new EnumMap<>(Language.class);
        map.put(Language.EN, en);
        map.put(Language.HI, hi);
        map.put(Language.KN, kn);
        map.put(Language.TA, ta);
        map.put(Language.TE, te);
        SIMPLE_NAMES.put(key, map);
    }

    public ReferenceRange getReferenceRange(HealthParamKey key) {
        return REFERENCE_RANGES.get(key);
    }

    public HealthStatusLevel computeParameterStatus(HealthParamKey key, double value, PatientRangeOverride override) {
        ReferenceRange base = REFERENCE_RANGES.get(key);
        double normalMin = override != null ? override.getNormalMin() : base.getNormalMin();
        double normalMax = override != null ? override.getNormalMax() : base.getNormalMax();
        double amberLowMin = (override != null && override.getAmberLowMin() != null)
                ? override.getAmberLowMin()
                : (base.getAmberLowMin() != null ? base.getAmberLowMin() : normalMin);
        double amberHighMax = override != null ? override.getAmberHighMax() : base.getAmberHighMax();

        if (value >= normalMin && value <= normalMax) {
            return HealthStatusLevel.GREEN;
        }
        if (value >= amberLowMin && value <= amberHighMax) {
            return HealthStatusLevel.AMBER;
        }
        return HealthStatusLevel.RED;
    }

    public int computeMarkerPercent(HealthParamKey key, double value) {
        ReferenceRange def = REFERENCE_RANGES.get(key);
        double pct = ((value - def.getMinScale()) / (def.getMaxScale() - def.getMinScale())) * 100.0;
        return Math.max(4, Math.min(96, (int) Math.round(pct)));
    }

    public EvaluatedHealthParam evaluateSingleParameter(HealthParamKey key, double numericValue,
                                                        String displayValue, String sourceLabel,
                                                        String recordedAt, PatientRangeOverride override) {
        ReferenceRange def = REFERENCE_RANGES.get(key);
        double normalMin = override != null ? override.getNormalMin() : def.getNormalMin();
        double normalMax = override != null ? override.getNormalMax() : def.getNormalMax();
        Double amberLowMin = override != null ? override.getAmberLowMin() : def.getAmberLowMin();
        double amberHighMax = override != null ? override.getAmberHighMax() : def.getAmberHighMax();

        return new EvaluatedHealthParam(
                key,
                def.getMedicalName(),
                displayValue != null ? displayValue : (numericValue + " " + def.getUnit()),
                numericValue,
                def.getUnit(),
                computeParameterStatus(key, numericValue, override),
                def,
                normalMin,
                normalMax,
                amberLowMin,
                amberHighMax,
                computeMarkerPercent(key, numericValue),
                sourceLabel,
                recordedAt
        );
    }

    public List<EvaluatedHealthParam> extractPatientParameters(Patient patient,
                                                               Map<HealthParamKey, PatientRangeOverride> overrides) {
        List<EvaluatedHealthParam> items = new ArrayList<>();
        Map<HealthParamKey, PatientRangeOverride> safeOverrides = overrides != null ? overrides : Map.of();

        VitalReading latest = patient.getLatestVitals();
        if (latest != null) {
            String src = latest.getSource().getCode().toUpperCase(Locale.ROOT);
            String ts = latest.getTimestamp();
            items.add(evaluateSingleParameter(HealthParamKey.SYSTOLIC_BP, latest.getSystolicBP(),
                    latest.getSystolicBP() + " / " + latest.getDiastolicBP() + " mmHg",
                    src, ts, safeOverrides.get(HealthParamKey.SYSTOLIC_BP)));
            items.add(evaluateSingleParameter(HealthParamKey.FASTING_SUGAR, latest.getBloodSugar(),
                    latest.getBloodSugar() + " mg/dL",
                    src, ts, safeOverrides.get(HealthParamKey.FASTING_SUGAR)));
            items.add(evaluateSingleParameter(HealthParamKey.SPO2, latest.getSpo2(),
                    latest.getSpo2() + "%",
                    src, ts, safeOverrides.get(HealthParamKey.SPO2)));
            items.add(evaluateSingleParameter(HealthParamKey.TEMPERATURE_F, latest.getTemperatureF(),
                    String.format(Locale.US, "%.1f °F", latest.getTemperatureF()),
                    src, ts, safeOverrides.get(HealthParamKey.TEMPERATURE_F)));
            items.add(evaluateSingleParameter(HealthParamKey.HEART_RATE, latest.getHeartRate(),
                    latest.getHeartRate() + " bpm",
                    src, ts, safeOverrides.get(HealthParamKey.HEART_RATE)));
        }

        Set<HealthParamKey> seen = EnumSet.noneOf(HealthParamKey.class);
        for (MedicalRecord rec : patient.getRecords()) {
            String text = rec.getTitle() + " " + rec.getSummary();
            extractRegexParam(text, "(?i)HbA1c\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)\\s*%", HealthParamKey.HBA1C, "%", rec, seen, safeOverrides, items);
            extractRegexParam(text, "(?i)PP\\s*(?:avg|sugar|glucose)?\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)\\s*mg/dL", HealthParamKey.POST_MEAL_SUGAR, " mg/dL", rec, seen, safeOverrides, items);
            extractRegexParam(text, "(?i)(?:LDL|Cholesterol)\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)\\s*mg/dL", HealthParamKey.CHOLESTEROL, " mg/dL", rec, seen, safeOverrides, items);
            extractRegexParam(text, "(?i)(?:Hemoglobin|Haemoglobin|Hb)\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)\\s*g/dL", HealthParamKey.HEMOGLOBIN, " g/dL", rec, seen, safeOverrides, items);
            extractRegexParam(text, "(?i)Creatinine\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)\\s*mg/dL", HealthParamKey.CREATININE, " mg/dL", rec, seen, safeOverrides, items);
            extractRegexParam(text, "(?i)BMI\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)", HealthParamKey.BMI, " kg/m²", rec, seen, safeOverrides, items);
        }

        return items;
    }

    private void extractRegexParam(String text, String regex, HealthParamKey key, String unitSuffix,
                                   MedicalRecord rec, Set<HealthParamKey> seen,
                                   Map<HealthParamKey, PatientRangeOverride> overrides,
                                   List<EvaluatedHealthParam> items) {
        if (seen.contains(key)) return;
        Matcher m = Pattern.compile(regex).matcher(text);
        if (m.find()) {
            seen.add(key);
            double val = Double.parseDouble(m.group(1));
            String display = (val == Math.floor(val) ? String.valueOf((int) val) : String.valueOf(val)) + unitSuffix;
            items.add(evaluateSingleParameter(key, val, display, rec.getTitle(), rec.getDate(), overrides.get(key)));
        }
    }

    public SimpleExplanation getOfflineFallbackExplanation(EvaluatedHealthParam param, Language language) {
        Language lang = language != null ? language : Language.EN;
        String name = SIMPLE_NAMES.get(param.getKey()).getOrDefault(lang, SIMPLE_NAMES.get(param.getKey()).get(Language.EN));
        String val = param.getDisplayValue();
        boolean isLow = param.getNumericValue() < param.getEffectiveNormalMin();
        String normalRange = param.getRange().getPlainNormalRange();

        return switch (lang) {
            case HI -> switch (param.getStatus()) {
                case GREEN -> new SimpleExplanation(
                        "आपका " + name + " (" + val + ") सामान्य है और ठीक दिख रहा है।",
                        "यह नंबर बताता है कि शरीर में " + name + " सही सीमा (" + normalRange + ") के अंदर है। आपकी दवा और दिनचर्या अच्छा काम कर रही है।",
                        List.of("अपनी दवाइयाँ समय पर लेते रहें।", "रोज़ थोड़ा टहलें और सादा घर का खाना खाएँ।"), false);
                case AMBER -> new SimpleExplanation(
                        "आपका " + name + " (" + val + ") थोड़ा " + (isLow ? "कम" : "ज़्यादा") + " है, इस पर ध्यान रखें।",
                        "यह रीडिंग सामान्य सीमा से थोड़ा बाहर है। अभी घबराने की बात नहीं है, पर इसे सही रखने के लिए रोज़ जांच ज़रूरी है।",
                        List.of("आज कोई भी दवा की खुराक न छोड़ें।", "नमक और मीठा कम रखें और कल फिर रीडिंग जाँचें।"), false);
                case RED -> new SimpleExplanation(
                        "आपका " + name + " (" + val + ") सामान्य से काफी " + (isLow ? "कम" : "अधिक") + " है — कृपया जल्द डॉक्टर से बात करें।",
                        "यह मान सुरक्षित सीमा से बाहर है और शरीर पर दबाव डाल सकता है। डॉक्टर की सलाह से दवा में तुरंत मदद मिल सकती है।",
                        List.of("आज ही अपने डॉक्टर या आशा कार्यकर्ता को यह रीडिंग दिखाएँ।", "चक्कर, सीने में दर्द या सांस फूलने पर तुरंत 108 पर कॉल करें।"), false);
            };
            case KN -> switch (param.getStatus()) {
                case GREEN -> new SimpleExplanation(
                        "ನಿಮ್ಮ " + name + " (" + val + ") ಸಾಮಾನ್ಯವಾಗಿದೆ ಮತ್ತು ಉತ್ತಮವಾಗಿದೆ.",
                        "ಈ ಸಂಖ್ಯೆಯು ನಿಮ್ಮ " + name + " ಸುರಕ್ಷಿತ ಮಿತಿಯ (" + normalRange + ") ಒಳಗಿದೆ ಎಂದು ತೋರಿಸುತ್ತದೆ.",
                        List.of("ನಿಮ್ಮ ಮಾತ್ರೆಗಳನ್ನು ಪ್ರತಿದಿನ ಸಮಯಕ್ಕೆ ಸರಿಯಾಗಿ ತೆಗೆದುಕೊಳ್ಳಿ.", "ಪ್ರತಿದಿನ ಸ್ವಲ್ಪ ನಡೆಯಿರಿ ಮತ್ತು ಸರಳ ಮನೆ ಆಹಾರ ಸೇವಿಸಿ."), false);
                case AMBER -> new SimpleExplanation(
                        "ನಿಮ್ಮ " + name + " (" + val + ") ಸ್ವಲ್ಪ " + (isLow ? "ಕಡಿಮೆ" : "ಹೆಚ್ಚಾಗಿದೆ") + ", ಇದರ ಮೇಲೆ ಗಮನ ಇರಲಿ.",
                        "ಈ ರೀಡಿಂಗ್ ಸಾಮಾನ್ಯ ಮಿತಿಗಿಂತ ಸ್ವಲ್ಪ ಹೊರಗಿದೆ. ಔಷಧ ಸಮಯಪಾಲನೆ ಸಹಾಯ ಮಾಡುತ್ತದೆ.",
                        List.of("ಇಂದು ಯಾವುದೇ ಮಾತ್ರೆ ಡೋಸ್ ತಪ್ಪಿಸಬೇಡಿ.", "ಉಪ್ಪು ಮತ್ತು ಸಿಹಿ ಕಡಿಮೆ ಮಾಡಿ, ನಾಳೆ ಮತ್ತೆ ಪರೀಕ್ಷಿಸಿ."), false);
                case RED -> new SimpleExplanation(
                        "ನಿಮ್ಮ " + name + " (" + val + ") ಮಿತಿಗಿಂತ ತುಂಬಾ " + (isLow ? "ಕಡಿಮೆ" : "ಹೆಚ್ಚಾಗಿದೆ") + " — ದಯವಿಟ್ಟು ಬೇಗ ವೈದ್ಯರೊಂದಿಗೆ ಮಾತನಾಡಿ.",
                        "ಈ ಮೌಲ್ಯವು ಸುರಕ್ಷಿತ ಮಿತಿಗಿಂತ ಹೊರಗಿದ್ದು ವೈದ್ಯರ ಸಲಹೆ ಅಗತ್ಯವಿದೆ.",
                        List.of("ಇಂದೇ ನಿಮ್ಮ ವೈದ್ಯರಿಗೆ ಅಥವಾ ಆಶಾ ಕಾರ್ಯಕರ್ತರಿಗೆ ಕರೆ ಮಾಡಿ.", "ಅಸ್ವಸ್ಥತೆ ಅಥವಾ ಉಸಿರಾಟದ ತೊಂದರೆಯಾದರೆ 108 ಕ್ಕೆ ಕರೆ ಮಾಡಿ."), false);
            };
            case TA -> switch (param.getStatus()) {
                case GREEN -> new SimpleExplanation(
                        "உங்கள் " + name + " (" + val + ") சாதாரணமாகவும் நன்றாகவும் உள்ளது.",
                        "இந்த அளவு பாதுகாப்பான வரம்பிற்குள் (" + normalRange + ") உள்ளது.",
                        List.of("மருந்துகளை தினமும் சரியான நேரத்தில் எடுத்துக் கொள்ளுங்கள்.", "தினமும் சிறிது நேரம் நடந்து எளிய உணவை உண்ணுங்கள்."), false);
                case AMBER -> new SimpleExplanation(
                        "உங்கள் " + name + " (" + val + ") சற்று " + (isLow ? "குறைவாக" : "அதிகமாக") + " உள்ளது; கவனமாக இருங்கள்.",
                        "இந்த அளவு வழக்கமான வரம்பை விட சற்று மாறியுள்ளது.",
                        List.of("இன்று எந்த மருந்தையும் தவறவிடாதீர்கள்.", "உப்பு, இனிப்பைக் குறைத்து நாளை மீண்டும் அளவைப் பாருங்கள்."), false);
                case RED -> new SimpleExplanation(
                        "உங்கள் " + name + " (" + val + ") பாதுகாப்பான அளவை விட " + (isLow ? "மிகக் குறைவாக" : "மிக அதிகமாக") + " உள்ளது — விரைவில் மருத்துவரிடம் பேசுங்கள்.",
                        "இந்த அளவு உடலுக்கு அழுத்தம் கொடுக்கலாம் என்பதால் மருத்துவரின் ஆலோசனை உடனே தேவைப்படுகிறது.",
                        List.of("இன்றே உங்கள் மருத்துவர் அல்லது சுகாதாரப் பணியாளரைத் தொடர்பு கொள்ளுங்கள்.", "உடல்நலக்குறைவு இருந்தால் 108 அழைக்கவும்."), false);
            };
            case TE -> switch (param.getStatus()) {
                case GREEN -> new SimpleExplanation(
                        "మీ " + name + " (" + val + ") సాధారణంగా మరియు బాగుంది.",
                        "ఈ విలువ సురక్షితమైన సాధారణ స్థాయి (" + normalRange + ") లోపల ఉంది.",
                        List.of("మీ మందులను రోజూ సమయానికి వేసుకోండి.", "రోజూ కొద్దిసేపు నడవండి మరియు సాధారణ ఇంటి భోజనం తీసుకోండి."), false);
                case AMBER -> new SimpleExplanation(
                        "మీ " + name + " (" + val + ") కొద్దిగా " + (isLow ? "తక్కువగా" : "ఎక్కువగా") + " ఉంది, దీనిపై శ్రద్ధ పెట్టండి.",
                        "ఈ రీడింగ్ సాధారణ పరిధి కంటే కొంచెం బయట ఉంది.",
                        List.of("ఈ రోజు ఏ మందునూ మర్చిపోకండి.", "ఉప్పు, తీపి తగ్గించి రేపు మళ్లీ పరీక్షించండి."), false);
                case RED -> new SimpleExplanation(
                        "మీ " + name + " (" + val + ") సాధారణం కంటే చాలా " + (isLow ? "తక్కువగా" : "ఎక్కువగా") + " ఉంది — త్వరగా డాక్టర్‌తో మాట్లాడండి.",
                        "ఈ విలువ సురక్షిత స్థాయి దాటింది కాబట్టి డాక్టర్ సలహా తీసుకోవడం అవసరం.",
                        List.of("ఈ రోజే మీ డాక్టర్ లేదా ఆరోగ్య కార్యకర్తకు తెలియజేయండి.", "నలతగా ఉంటే వెంటనే 108కు కాల్ చేయండి."), false);
            };
            case EN -> switch (param.getStatus()) {
                case GREEN -> new SimpleExplanation(
                        "Your " + name + " is " + val + ", which looks good and normal.",
                        "This number is inside the healthy range (" + normalRange + "). Your medicines and daily habits are keeping this steady.",
                        List.of("Keep taking your medicines on time every day.", "Drink enough water and continue light daily walking."), false);
                case AMBER -> new SimpleExplanation(
                        "Your " + name + " (" + val + ") is a little " + (isLow ? "low" : "high") + ". Keep an eye on this today.",
                        "This reading is slightly outside the normal range (" + normalRange + "). Stay careful with food and medicines so it does not worsen.",
                        List.of("Take your scheduled medicines on time without skipping.", "Avoid extra salt, sweets, or heavy fried food today, and re-check tomorrow."), false);
                case RED -> new SimpleExplanation(
                        "Your " + name + " (" + val + ") is much " + (isLow ? "lower" : "higher") + " than safe levels. Talk to your doctor soon.",
                        "This reading is outside the safe zone (" + normalRange + ") and puts stress on your body. Your doctor may need to adjust your medicine quickly.",
                        List.of("Contact your doctor or village health worker today to share this reading.", "Rest quietly and call your doctor or 108 immediately if you feel dizzy, breathless, or unwell."), false);
            };
        };
    }
}
