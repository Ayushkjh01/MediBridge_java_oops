package com.medibridge.service;

import com.medibridge.model.enums.ChannelType;

/**
 * Strategy interface for polymorphic alert dispatch (WhatsApp, SMS, etc.).
 */
public interface NotificationChannel {
    ChannelType getChannelType();

    record DispatchResponse(boolean ok, String provider, boolean configured, String status, String error, String rawResponse) {}

    String buildDeepLink(String fullPhone, String messageBody);

    DispatchResponse dispatchViaProvider(String toPhone, String messageBody, String templateId);
}
