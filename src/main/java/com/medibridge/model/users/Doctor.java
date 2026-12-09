package com.medibridge.model.users;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;
import com.medibridge.model.enums.UserRole;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Doctor entity extending PortalUser.
 */
public class Doctor extends PortalUser {
    private String specialty;
    private String hospital;
    private int experienceYears;
    private final List<String> languages;
    private final List<String> availableSlots;

    public Doctor(String id, String name, String specialty, String hospital, int experienceYears,
                  List<String> languages, String email, String phone, String password,
                  String photoUrl, List<String> availableSlots) {
        super(id, name, phone, photoUrl, Language.EN, ChannelType.BOTH, true, email, password);
        this.specialty = specialty;
        this.hospital = hospital;
        this.experienceYears = experienceYears;
        this.languages = new ArrayList<>(languages != null ? languages : List.of("English"));
        this.availableSlots = new ArrayList<>(availableSlots != null ? availableSlots : List.of());
    }

    @Override
    public UserRole getRole() {
        return UserRole.DOCTOR;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public String getHospital() {
        return hospital;
    }

    public void setHospital(String hospital) {
        this.hospital = hospital;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    public List<String> getLanguages() {
        return Collections.unmodifiableList(languages);
    }

    public List<String> getAvailableSlots() {
        return Collections.unmodifiableList(availableSlots);
    }

    @Override
    public String getSummaryLine() {
        return String.format("%s — %s (%s, %d yrs exp)", getName(), specialty, hospital, experienceYears);
    }
}
