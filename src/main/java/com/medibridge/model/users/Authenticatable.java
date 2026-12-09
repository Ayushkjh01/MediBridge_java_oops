package com.medibridge.model.users;

import com.medibridge.model.enums.UserRole;

/**
 * Contract for any user account that can log into a MediBridge portal.
 */
public interface Authenticatable {
    String getId();
    UserRole getRole();
    boolean authenticateByPassword(String emailOrPhone, String rawPassword);
}
