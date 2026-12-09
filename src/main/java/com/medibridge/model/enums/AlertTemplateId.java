package com.medibridge.model.enums;

public enum AlertTemplateId {
    DOC_CRITICAL_MOVED("doc_critical_moved", true),
    DOC_THRESHOLD_CROSSED("doc_threshold_crossed", true),
    DOC_SOS_PRESSED("doc_sos_pressed", true),
    DOC_MISSED_DOSES("doc_missed_doses", false),
    DOC_MISSED_APPOINTMENT("doc_missed_appointment", false),

    PAT_MISSED_DOSE("pat_missed_dose", false),
    PAT_MISSED_CHECKIN("pat_missed_checkin", false),
    PAT_APPT_REMINDER("pat_appt_reminder", false),
    PAT_MISSED_APPT("pat_missed_appt", false),
    PAT_DOCTOR_UPDATE("pat_doctor_update", false),
    PAT_READING_ATTENTION("pat_reading_attention", false),

    MANUAL_DOCTOR_NOTE("manual_doctor_note", false),
    MANUAL_PATIENT_NOTE("manual_patient_note", false);

    private final String code;
    private final boolean defaultCriticalBypassQuiet;

    AlertTemplateId(String code, boolean defaultCriticalBypassQuiet) {
        this.code = code;
        this.defaultCriticalBypassQuiet = defaultCriticalBypassQuiet;
    }

    public String getCode() {
        return code;
    }

    public boolean isDefaultCriticalBypassQuiet() {
        return defaultCriticalBypassQuiet;
    }

    public static AlertTemplateId fromCode(String code) {
        if (code == null) return MANUAL_DOCTOR_NOTE;
        for (AlertTemplateId t : values()) {
            if (t.code.equalsIgnoreCase(code.trim())) {
                return t;
            }
        }
        return MANUAL_DOCTOR_NOTE;
    }
}
