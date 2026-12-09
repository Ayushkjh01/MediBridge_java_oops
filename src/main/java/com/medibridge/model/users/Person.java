package com.medibridge.model.users;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;

/**
 * Abstract base class representing any person in the MediBridge ecosystem.
 * Demonstrates Encapsulation and Abstraction.
 */
public abstract class Person implements AlertRecipient {
    private final String id;
    private String name;
    private String phone;
    private String photoUrl;
    private Language preferredLanguage;
    private ChannelType alertChannel;
    private boolean alertConsent;

    protected Person(String id, String name, String phone, String photoUrl,
                     Language preferredLanguage, ChannelType alertChannel, boolean alertConsent) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.photoUrl = photoUrl;
        this.preferredLanguage = preferredLanguage != null ? preferredLanguage : Language.EN;
        this.alertChannel = alertChannel != null ? alertChannel : ChannelType.WHATSAPP;
        this.alertConsent = alertConsent;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    @Override
    public Language getPreferredLanguage() {
        return preferredLanguage;
    }

    public void setPreferredLanguage(Language preferredLanguage) {
        this.preferredLanguage = preferredLanguage;
    }

    @Override
    public ChannelType getAlertChannel() {
        return alertChannel;
    }

    public void setAlertChannel(ChannelType alertChannel) {
        this.alertChannel = alertChannel;
    }

    @Override
    public boolean isAlertConsent() {
        return alertConsent;
    }

    public void setAlertConsent(boolean alertConsent) {
        this.alertConsent = alertConsent;
    }

    /**
     * Polymorphic summary representation rendered differently by Doctor, Patient, and CHW.
     */
    public abstract String getSummaryLine();

    public static String normalizeLast10Digits(String rawPhone) {
        if (rawPhone == null) return "";
        String digits = rawPhone.replaceAll("[^0-9]", "");
        return digits.length() > 10 ? digits.substring(digits.length() - 10) : digits;
    }
}
