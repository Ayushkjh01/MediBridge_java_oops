package com.medibridge.model.users;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;
import com.medibridge.model.enums.UserRole;

/**
 * Contract for any participant who can receive WhatsApp/SMS notifications.
 */
public interface AlertRecipient {
    String getId();
    String getName();
    String getPhone();
    UserRole getRole();
    Language getPreferredLanguage();
    ChannelType getAlertChannel();
    boolean isAlertConsent();
}
