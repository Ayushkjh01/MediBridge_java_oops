package com.medibridge.model.messaging;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;
import com.medibridge.model.enums.UserRole;

public class UserMessagingProfile {
    private final String userId;
    private final UserRole role;
    private final String name;
    private String countryCode;
    private String phoneNumber;
    private Language preferredLanguage;
    private ChannelType preferredChannel;
    private boolean consentGiven;

    public UserMessagingProfile(String userId, UserRole role, String name, String countryCode,
                                String phoneNumber, Language preferredLanguage,
                                ChannelType preferredChannel, boolean consentGiven) {
        this.userId = userId;
        this.role = role;
        this.name = name;
        this.countryCode = countryCode != null ? countryCode : "+91";
        this.phoneNumber = phoneNumber;
        this.preferredLanguage = preferredLanguage != null ? preferredLanguage : Language.EN;
        this.preferredChannel = preferredChannel != null ? preferredChannel : ChannelType.WHATSAPP;
        this.consentGiven = consentGiven;
    }

    public String formatFullPhone() {
        String code = countryCode == null ? "+91" : countryCode.trim();
        String digits = phoneNumber == null ? "" : phoneNumber.replaceAll("[^0-9]", "");
        String cleanCode = code.startsWith("+") ? code : "+" + code;
        return cleanCode + digits;
    }

    public String getUserId() { return userId; }
    public UserRole getRole() { return role; }
    public String getName() { return name; }
    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public Language getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(Language preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    public ChannelType getPreferredChannel() { return preferredChannel; }
    public void setPreferredChannel(ChannelType preferredChannel) { this.preferredChannel = preferredChannel; }
    public boolean isConsentGiven() { return consentGiven; }
    public void setConsentGiven(boolean consentGiven) { this.consentGiven = consentGiven; }
}
