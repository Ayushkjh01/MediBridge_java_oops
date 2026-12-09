package com.medibridge.model.users;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;

/**
 * Abstract authenticated portal user (Doctor or Patient).
 * Demonstrates Inheritance and shared authentication behavior.
 */
public abstract class PortalUser extends Person implements Authenticatable {
    private String email;
    private String password;

    protected PortalUser(String id, String name, String phone, String photoUrl,
                         Language preferredLanguage, ChannelType alertChannel, boolean alertConsent,
                         String email, String password) {
        super(id, name, phone, photoUrl, preferredLanguage, alertChannel, alertConsent);
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public boolean authenticateByPassword(String emailOrPhone, String rawPassword) {
        if (emailOrPhone == null || rawPassword == null) return false;
        String trimmedId = emailOrPhone.trim().toLowerCase();
        String phone10 = normalizeLast10Digits(emailOrPhone);
        boolean idMatches = (email != null && email.equalsIgnoreCase(trimmedId))
                || (phone10.length() == 10 && normalizeLast10Digits(getPhone()).equals(phone10));
        return idMatches && password != null && password.equals(rawPassword);
    }
}
