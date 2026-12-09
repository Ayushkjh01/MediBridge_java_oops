package com.medibridge.model.messaging;

import com.medibridge.model.enums.AlertTemplateId;
import com.medibridge.model.enums.MessagingMode;

import java.util.EnumMap;
import java.util.Map;

public class MessagingSettings {
    private MessagingMode mode;
    private boolean providerEndpointFlag;
    private boolean fallbackToSms;
    private boolean quietHoursEnabled;
    private int quietStartHour;
    private int quietEndHour;
    private final Map<AlertTemplateId, Boolean> ruleToggles;

    public MessagingSettings() {
        this.mode = MessagingMode.DEMO;
        this.providerEndpointFlag = false;
        this.fallbackToSms = true;
        this.quietHoursEnabled = true;
        this.quietStartHour = 22;
        this.quietEndHour = 7;
        this.ruleToggles = new EnumMap<>(AlertTemplateId.class);
        for (AlertTemplateId id : AlertTemplateId.values()) {
            this.ruleToggles.put(id, true);
        }
    }

    public boolean isRuleEnabled(AlertTemplateId ruleId) {
        if (ruleId == null) return true;
        return ruleToggles.getOrDefault(ruleId, true);
    }

    public void setRuleEnabled(AlertTemplateId ruleId, boolean enabled) {
        if (ruleId != null) {
            ruleToggles.put(ruleId, enabled);
        }
    }

    public MessagingMode getMode() { return mode; }
    public void setMode(MessagingMode mode) { this.mode = mode; }
    public boolean isProviderEndpointFlag() { return providerEndpointFlag; }
    public void setProviderEndpointFlag(boolean providerEndpointFlag) { this.providerEndpointFlag = providerEndpointFlag; }
    public boolean isFallbackToSms() { return fallbackToSms; }
    public void setFallbackToSms(boolean fallbackToSms) { this.fallbackToSms = fallbackToSms; }
    public boolean isQuietHoursEnabled() { return quietHoursEnabled; }
    public void setQuietHoursEnabled(boolean quietHoursEnabled) { this.quietHoursEnabled = quietHoursEnabled; }
    public int getQuietStartHour() { return quietStartHour; }
    public void setQuietStartHour(int quietStartHour) { this.quietStartHour = quietStartHour; }
    public int getQuietEndHour() { return quietEndHour; }
    public void setQuietEndHour(int quietEndHour) { this.quietEndHour = quietEndHour; }
    public Map<AlertTemplateId, Boolean> getRuleToggles() { return ruleToggles; }
}
