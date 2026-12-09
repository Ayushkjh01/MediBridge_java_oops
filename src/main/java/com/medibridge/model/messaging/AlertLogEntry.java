package com.medibridge.model.messaging;

import com.medibridge.model.enums.*;

public class AlertLogEntry {
    private final String id;
    private final String timestamp;
    private final String recipientId;
    private final String recipientName;
    private final String recipientPhone;
    private final UserRole recipientRole;
    private final ChannelType channel;
    private final ChannelType effectiveChannel;
    private final Language language;
    private final AlertTemplateId templateId;
    private final String messageBody;
    private AlertStatus status;
    private final MessagingMode mode;
    private final boolean critical;
    private final String actionUrl;
    private String errorReason;
    private final String parentLogId;
    private final String senderId;
    private final String senderName;
    private boolean acknowledged;
    private String acknowledgedAt;

    public AlertLogEntry(String id, String timestamp, String recipientId, String recipientName,
                         String recipientPhone, UserRole recipientRole, ChannelType channel,
                         ChannelType effectiveChannel, Language language, AlertTemplateId templateId,
                         String messageBody, AlertStatus status, MessagingMode mode, boolean critical,
                         String actionUrl, String errorReason, String parentLogId,
                         String senderId, String senderName) {
        this.id = id;
        this.timestamp = timestamp;
        this.recipientId = recipientId;
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.recipientRole = recipientRole;
        this.channel = channel;
        this.effectiveChannel = effectiveChannel;
        this.language = language;
        this.templateId = templateId;
        this.messageBody = messageBody;
        this.status = status;
        this.mode = mode;
        this.critical = critical;
        this.actionUrl = actionUrl;
        this.errorReason = errorReason;
        this.parentLogId = parentLogId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.acknowledged = false;
    }

    public void acknowledge(String nowIso) {
        this.acknowledged = true;
        if (this.acknowledgedAt == null) {
            this.acknowledgedAt = nowIso;
        }
    }

    public String getId() { return id; }
    public String getTimestamp() { return timestamp; }
    public String getRecipientId() { return recipientId; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public UserRole getRecipientRole() { return recipientRole; }
    public ChannelType getChannel() { return channel; }
    public ChannelType getEffectiveChannel() { return effectiveChannel; }
    public Language getLanguage() { return language; }
    public AlertTemplateId getTemplateId() { return templateId; }
    public String getMessageBody() { return messageBody; }
    public AlertStatus getStatus() { return status; }
    public void setStatus(AlertStatus status) { this.status = status; }
    public MessagingMode getMode() { return mode; }
    public boolean isCritical() { return critical; }
    public String getActionUrl() { return actionUrl; }
    public String getErrorReason() { return errorReason; }
    public void setErrorReason(String errorReason) { this.errorReason = errorReason; }
    public String getParentLogId() { return parentLogId; }
    public String getSenderId() { return senderId; }
    public String getSenderName() { return senderName; }
    public boolean isAcknowledged() { return acknowledged; }
    public String getAcknowledgedAt() { return acknowledgedAt; }
}
