package com.medibridge.model.donor;

import com.medibridge.model.enums.BloodGroup;
import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;

public class BloodDonor {
    private final String id;
    private final String fullName;
    private final int age;
    private final String sex; // male, female, other
    private final double weightKg;
    private final BloodGroup bloodGroup;
    private final String city;
    private final String area;
    private final String pinCode;
    private final String mobile;
    private final boolean mobileVerified;
    private final Language preferredLanguage;
    private final ChannelType preferredChannel;
    private String lastDonationDate; // YYYY-MM-DD
    private boolean availableNow;
    private boolean alertsPaused;
    private int availabilityRadiusKm;
    private final EligibilityQuestions eligibilityQuestions;
    private final boolean consentContact;
    private final boolean consentPublicFirstName;
    private final String createdAt;

    public BloodDonor(String id, String fullName, int age, String sex, double weightKg,
                      BloodGroup bloodGroup, String city, String area, String pinCode,
                      String mobile, boolean mobileVerified, Language preferredLanguage,
                      ChannelType preferredChannel, String lastDonationDate, boolean availableNow,
                      boolean alertsPaused, int availabilityRadiusKm,
                      EligibilityQuestions eligibilityQuestions, boolean consentContact,
                      boolean consentPublicFirstName, String createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.age = age;
        this.sex = sex != null ? sex : "male";
        this.weightKg = weightKg;
        this.bloodGroup = bloodGroup;
        this.city = city;
        this.area = area;
        this.pinCode = pinCode;
        this.mobile = mobile;
        this.mobileVerified = mobileVerified;
        this.preferredLanguage = preferredLanguage != null ? preferredLanguage : Language.EN;
        this.preferredChannel = preferredChannel != null ? preferredChannel : ChannelType.WHATSAPP;
        this.lastDonationDate = lastDonationDate;
        this.availableNow = availableNow;
        this.alertsPaused = alertsPaused;
        this.availabilityRadiusKm = availabilityRadiusKm;
        this.eligibilityQuestions = eligibilityQuestions != null ? eligibilityQuestions : EligibilityQuestions.allEligible();
        this.consentContact = consentContact;
        this.consentPublicFirstName = consentPublicFirstName;
        this.createdAt = createdAt;
    }

    public String getFirstName() {
        if (fullName == null || fullName.isBlank()) return "Anonymous";
        return fullName.trim().split("\\s+")[0];
    }

    public String getId() { return id; }
    public String getFullName() { return fullName; }
    public int getAge() { return age; }
    public String getSex() { return sex; }
    public double getWeightKg() { return weightKg; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public String getCity() { return city; }
    public String getArea() { return area; }
    public String getPinCode() { return pinCode; }
    public String getMobile() { return mobile; }
    public boolean isMobileVerified() { return mobileVerified; }
    public Language getPreferredLanguage() { return preferredLanguage; }
    public ChannelType getPreferredChannel() { return preferredChannel; }
    public String getLastDonationDate() { return lastDonationDate; }
    public void setLastDonationDate(String lastDonationDate) { this.lastDonationDate = lastDonationDate; }
    public boolean isAvailableNow() { return availableNow; }
    public void setAvailableNow(boolean availableNow) { this.availableNow = availableNow; }
    public boolean isAlertsPaused() { return alertsPaused; }
    public void setAlertsPaused(boolean alertsPaused) { this.alertsPaused = alertsPaused; }
    public int getAvailabilityRadiusKm() { return availabilityRadiusKm; }
    public void setAvailabilityRadiusKm(int availabilityRadiusKm) { this.availabilityRadiusKm = availabilityRadiusKm; }
    public EligibilityQuestions getEligibilityQuestions() { return eligibilityQuestions; }
    public boolean isConsentContact() { return consentContact; }
    public boolean isConsentPublicFirstName() { return consentPublicFirstName; }
    public String getCreatedAt() { return createdAt; }
}
