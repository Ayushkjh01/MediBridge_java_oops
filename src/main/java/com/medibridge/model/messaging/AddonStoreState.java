package com.medibridge.model.messaging;

import com.medibridge.model.enums.HealthParamKey;
import com.medibridge.model.health.PatientRangeOverride;

import java.util.*;

public class AddonStoreState {
    private final Map<String, UserMessagingProfile> profiles = new LinkedHashMap<>();
    private final MessagingSettings settings = new MessagingSettings();
    private final List<AlertLogEntry> alertLogs = new ArrayList<>();
    private final Map<String, Map<HealthParamKey, PatientRangeOverride>> customRanges = new LinkedHashMap<>();
    private boolean largerText = false;
    private final Map<String, String> patientViewModes = new LinkedHashMap<>(); // simple / detailed
    private final Map<String, String> layoutModes = new LinkedHashMap<>(); // focus / full

    public Map<String, UserMessagingProfile> getProfiles() { return profiles; }
    public MessagingSettings getSettings() { return settings; }
    public List<AlertLogEntry> getAlertLogs() { return alertLogs; }
    public Map<String, Map<HealthParamKey, PatientRangeOverride>> getCustomRanges() { return customRanges; }
    public boolean isLargerText() { return largerText; }
    public void setLargerText(boolean largerText) { this.largerText = largerText; }
    public Map<String, String> getPatientViewModes() { return patientViewModes; }
    public Map<String, String> getLayoutModes() { return layoutModes; }
}
