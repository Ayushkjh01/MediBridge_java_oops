package com.medibridge.model.donor;

import com.medibridge.model.enums.BloodGroup;
import com.medibridge.model.enums.Language;

import java.util.ArrayList;
import java.util.List;

public class OrganPledge {
    private final String id;
    private final String pledgeCode;
    private final String fullName;
    private final int age;
    private final String sex;
    private final BloodGroup bloodGroup;
    private final String city;
    private final String mobile;
    private final String email;
    private final Language preferredLanguage;
    private final String pledgeType; // after_death, living_donor, both
    private final boolean allSuitableOrgans;
    private final List<String> organs;
    private final List<String> medicalConditions;
    private final String medicalNotes;
    private final String nextOfKinName;
    private final String nextOfKinRelationship;
    private final String nextOfKinMobile;
    private final boolean familyInformedConfirmed;
    private final boolean consentChecked;
    private final String typedSignature;
    private final String signedDate;
    private String status; // active or withdrawn
    private final String createdAt;
    private String updatedAt;

    public OrganPledge(String id, String pledgeCode, String fullName, int age, String sex,
                       BloodGroup bloodGroup, String city, String mobile, String email,
                       Language preferredLanguage, String pledgeType, boolean allSuitableOrgans,
                       List<String> organs, List<String> medicalConditions, String medicalNotes,
                       String nextOfKinName, String nextOfKinRelationship, String nextOfKinMobile,
                       boolean familyInformedConfirmed, boolean consentChecked, String typedSignature,
                       String signedDate, String status, String createdAt, String updatedAt) {
        this.id = id;
        this.pledgeCode = pledgeCode;
        this.fullName = fullName;
        this.age = age;
        this.sex = sex;
        this.bloodGroup = bloodGroup;
        this.city = city;
        this.mobile = mobile;
        this.email = email;
        this.preferredLanguage = preferredLanguage;
        this.pledgeType = pledgeType;
        this.allSuitableOrgans = allSuitableOrgans;
        this.organs = new ArrayList<>(organs != null ? organs : List.of());
        this.medicalConditions = new ArrayList<>(medicalConditions != null ? medicalConditions : List.of());
        this.medicalNotes = medicalNotes != null ? medicalNotes : "";
        this.nextOfKinName = nextOfKinName;
        this.nextOfKinRelationship = nextOfKinRelationship;
        this.nextOfKinMobile = nextOfKinMobile;
        this.familyInformedConfirmed = familyInformedConfirmed;
        this.consentChecked = consentChecked;
        this.typedSignature = typedSignature;
        this.signedDate = signedDate;
        this.status = status != null ? status : "active";
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public boolean isActive() {
        return "active".equalsIgnoreCase(status);
    }

    public void withdraw(String nowIso) {
        this.status = "withdrawn";
        this.updatedAt = nowIso;
    }

    public String getId() { return id; }
    public String getPledgeCode() { return pledgeCode; }
    public String getFullName() { return fullName; }
    public int getAge() { return age; }
    public String getSex() { return sex; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public String getCity() { return city; }
    public String getMobile() { return mobile; }
    public String getEmail() { return email; }
    public Language getPreferredLanguage() { return preferredLanguage; }
    public String getPledgeType() { return pledgeType; }
    public boolean isAllSuitableOrgans() { return allSuitableOrgans; }
    public List<String> getOrgans() { return organs; }
    public List<String> getMedicalConditions() { return medicalConditions; }
    public String getMedicalNotes() { return medicalNotes; }
    public String getNextOfKinName() { return nextOfKinName; }
    public String getNextOfKinRelationship() { return nextOfKinRelationship; }
    public String getNextOfKinMobile() { return nextOfKinMobile; }
    public boolean isFamilyInformedConfirmed() { return familyInformedConfirmed; }
    public boolean isConsentChecked() { return consentChecked; }
    public String getTypedSignature() { return typedSignature; }
    public String getSignedDate() { return signedDate; }
    public String getStatus() { return status; }
    public String getCreatedAt() { return createdAt; }
    public String getUpdatedAt() { return updatedAt; }
}
