package com.medibridge.service;

import com.medibridge.model.enums.*;
import com.medibridge.model.messaging.*;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.*;

/**
 * Central messaging service layer enforcing consent, rule toggles, quiet hours,
 * offline queueing, SMS fallback, and polymorphic channel dispatch.
 */
public class MessagingService {
    private final MessageTemplateEngine templateEngine;
    private final WhatsAppChannel whatsAppChannel;
    private final SmsChannel smsChannel;

    public MessagingService() {
        this.templateEngine = new MessageTemplateEngine();
        this.whatsAppChannel = new WhatsAppChannel();
        this.smsChannel = new SmsChannel();
    }

    public record SendAlertRequest(
            UserMessagingProfile to,
            ChannelType channel,
            Language language,
            AlertTemplateId templateId,
            Map<String, String> variables,
            String customMessage,
            boolean isCritical,
            String actionUrl,
            AlertTemplateId ruleId,
            String senderId,
            String senderName,
            boolean bypassQuietHours,
            ZonedDateTime nowDate,
            boolean isOnline
    ) {}

    public record SendAlertResult(
            boolean sentOrLogged,
            String blockedReason,
            List<AlertLogEntry> logs,
            String whatsappUrl,
            String smsUrl
    ) {}

    public boolean isWithinQuietHours(ZonedDateTime date, int quietStartHour, int quietEndHour) {
        int hour = date.getHour();
        if (quietStartHour > quietEndHour) {
            return hour >= quietStartHour || hour < quietEndHour;
        }
        return hour >= quietStartHour && hour < quietEndHour;
    }

    public NotificationChannel getChannel(ChannelType type) {
        return type == ChannelType.SMS ? smsChannel : whatsAppChannel;
    }

    public SendAlertResult sendAlert(AddonStoreState addonState, SendAlertRequest input) {
        MessagingSettings settings = addonState.getSettings();
        ZonedDateTime now = input.nowDate() != null ? input.nowDate() : ZonedDateTime.now();
        String nowIso = now.toInstant().toString();

        // 1. Enforce explicit consent
        if (!input.to().isConsentGiven()) {
            return new SendAlertResult(false, "no_consent", List.of(), null, null);
        }

        // 2. Enforce automatic rule toggle
        if (input.ruleId() != null && !settings.isRuleEnabled(input.ruleId())) {
            return new SendAlertResult(false, "rule_disabled", List.of(), null, null);
        }

        // 3. Enforce quiet hours for non-critical automated alerts
        if (!input.isCritical() && !input.bypassQuietHours() && settings.isQuietHoursEnabled()
                && isWithinQuietHours(now, settings.getQuietStartHour(), settings.getQuietEndHour())) {
            return new SendAlertResult(false, "quiet_hours", List.of(), null, null);
        }

        Language language = input.language() != null ? input.language() : input.to().getPreferredLanguage();
        ChannelType requestedChannel = input.channel() != null ? input.channel() : input.to().getPreferredChannel();
        String fullPhone = input.to().formatFullPhone();
        String messageBody = (input.customMessage() != null && !input.customMessage().isBlank())
                ? input.customMessage().trim()
                : templateEngine.render(input.templateId(), language, input.variables());

        List<ChannelType> effectiveChannels = requestedChannel == ChannelType.BOTH
                ? List.of(ChannelType.WHATSAPP, ChannelType.SMS)
                : List.of(requestedChannel == ChannelType.SMS ? ChannelType.SMS : ChannelType.WHATSAPP);

        List<AlertLogEntry> created = new ArrayList<>();
        for (ChannelType effCh : effectiveChannels) {
            AlertStatus status = AlertStatus.PREVIEW_ONLY;
            String errorReason = null;

            if (!input.isOnline()) {
                status = AlertStatus.QUEUED;
            } else if (settings.getMode() == MessagingMode.PHONE) {
                status = AlertStatus.SENT;
            } else if (settings.getMode() == MessagingMode.PROVIDER) {
                if (!settings.isProviderEndpointFlag()) {
                    status = AlertStatus.FAILED;
                    errorReason = "Provider mode flag disabled or backend keys unconfigured.";
                } else {
                    NotificationChannel.DispatchResponse resp = getChannel(effCh)
                            .dispatchViaProvider(fullPhone, messageBody, input.templateId().getCode());
                    status = resp.ok() ? AlertStatus.SENT : AlertStatus.FAILED;
                    errorReason = resp.error();
                }
            }

            created.add(new AlertLogEntry(
                    "alog-" + UUID.randomUUID().toString().substring(0, 8),
                    nowIso,
                    input.to().getUserId(),
                    input.to().getName(),
                    fullPhone,
                    input.to().getRole(),
                    requestedChannel,
                    effCh,
                    language,
                    input.templateId(),
                    messageBody,
                    status,
                    settings.getMode(),
                    input.isCritical(),
                    input.actionUrl(),
                    errorReason,
                    null,
                    input.senderId(),
                    input.senderName()
            ));
        }

        List<AlertLogEntry> fallbackLogs = new ArrayList<>();
        for (AlertLogEntry log : created) {
            if (log.getStatus() == AlertStatus.FAILED
                    && log.getEffectiveChannel() == ChannelType.WHATSAPP
                    && settings.isFallbackToSms()
                    && !effectiveChannels.contains(ChannelType.SMS)) {
                AlertStatus fbStatus = !input.isOnline()
                        ? AlertStatus.QUEUED
                        : (settings.getMode() == MessagingMode.DEMO ? AlertStatus.PREVIEW_ONLY : AlertStatus.SENT);
                fallbackLogs.add(new AlertLogEntry(
                        "alog-fb-" + UUID.randomUUID().toString().substring(0, 6),
                        nowIso,
                        log.getRecipientId(),
                        log.getRecipientName(),
                        log.getRecipientPhone(),
                        log.getRecipientRole(),
                        log.getChannel(),
                        ChannelType.SMS,
                        log.getLanguage(),
                        log.getTemplateId(),
                        log.getMessageBody(),
                        fbStatus,
                        log.getMode(),
                        log.isCritical(),
                        log.getActionUrl(),
                        "Auto-fallback to SMS after WhatsApp failure.",
                        log.getId(),
                        log.getSenderId(),
                        log.getSenderName()
                ));
            }
        }

        List<AlertLogEntry> allNew = new ArrayList<>();
        allNew.addAll(fallbackLogs);
        allNew.addAll(created);

        for (int i = allNew.size() - 1; i >= 0; i--) {
            addonState.getAlertLogs().add(0, allNew.get(i));
        }
        while (addonState.getAlertLogs().size() > 100) {
            addonState.getAlertLogs().remove(addonState.getAlertLogs().size() - 1);
        }

        String waUrl = (requestedChannel == ChannelType.WHATSAPP || requestedChannel == ChannelType.BOTH)
                ? whatsAppChannel.buildDeepLink(fullPhone, messageBody) : null;
        String smsUrl = (requestedChannel == ChannelType.SMS || requestedChannel == ChannelType.BOTH)
                ? smsChannel.buildDeepLink(fullPhone, messageBody) : null;

        return new SendAlertResult(true, null, allNew, waUrl, smsUrl);
    }

    public int flushQueuedAlerts(AddonStoreState addonState) {
        int flushed = 0;
        AlertStatus target = addonState.getSettings().getMode() == MessagingMode.DEMO
                ? AlertStatus.PREVIEW_ONLY
                : AlertStatus.SENT;
        for (AlertLogEntry log : addonState.getAlertLogs()) {
            if (log.getStatus() == AlertStatus.QUEUED) {
                log.setStatus(target);
                log.setErrorReason(null);
                flushed++;
            }
        }
        return flushed;
    }

    public boolean acknowledgeLog(AddonStoreState addonState, String logId) {
        String nowIso = Instant.now().toString();
        for (AlertLogEntry log : addonState.getAlertLogs()) {
            if (log.getId().equals(logId)) {
                log.acknowledge(nowIso);
                return true;
            }
        }
        return false;
    }

    public boolean clearLog(AddonStoreState addonState, String logId) {
        return addonState.getAlertLogs().removeIf(l -> l.getId().equals(logId));
    }

    public NotificationChannel.DispatchResponse dispatchRawProviderAlert(String toPhone, ChannelType channel, String message, String templateId) {
        return getChannel(channel).dispatchViaProvider(toPhone, message, templateId);
    }
}
