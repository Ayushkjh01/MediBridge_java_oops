package com.medibridge.model.donor;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;

public class EmergencyAlertRecord {
    private final String id;
    private final String requestId;
    private final String donorId;
    private final String donorFirstName;
    private final String donorMaskedPhone;
    private final ChannelType channel;
    private final ChannelType effectiveChannel;
    private final Language language;
    private final String messageBody;
    private final String status; // Preview only, Sent, Queued, Blocked (Daily Cap), Blocked (Quiet Hours)
    private final boolean critical;
    private final boolean bypassedQuietHours;
    private final String timestamp;

    public EmergencyAlertRecord(String id, String requestId, String donorId, String donorFirstName,
                                String donorMaskedPhone, ChannelType channel, ChannelType effectiveChannel,
                                Language language, String messageBody, String status,
                                boolean critical, boolean bypassedQuietHours, String timestamp) {
        this.id = id;
        this.requestId = requestId;
        this.donorId = donorId;
        this.donorFirstName = donorFirstName;
        this.donorMaskedPhone = donorMaskedPhone;
        this.channel = channel;
        this.effectiveChannel = effectiveChannel;
        this.language = language;
        this.messageBody = messageBody;
        this.status = status;
        this.critical = critical;
        this.bypassedQuietHours = bypassedQuietHours;
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public String getRequestId() { return requestId; }
    public String getDonorId() { return donorId; }
    public String getDonorFirstName() { return donorFirstName; }
    public String getDonorMaskedPhone() { return donorMaskedPhone; }
    public ChannelType getChannel() { return channel; }
    public ChannelType getEffectiveChannel() { return effectiveChannel; }
    public Language getLanguage() { return language; }
    public String getMessageBody() { return messageBody; }
    public String getStatus() { return status; }
    public boolean isCritical() { return critical; }
    public boolean isBypassedQuietHours() { return bypassedQuietHours; }
    public String getTimestamp() { return timestamp; }
}
