package com.medibridge.service;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.util.EnvLoader;
import com.medibridge.util.JsonCodec;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

/**
 * SMS channel implementation supporting Twilio REST API, MSG91 API, and sms: deep links.
 */
public class SmsChannel implements NotificationChannel {
    private final HttpClient httpClient;

    public SmsChannel() {
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public ChannelType getChannelType() {
        return ChannelType.SMS;
    }

    @Override
    public String buildDeepLink(String fullPhone, String messageBody) {
        String encoded = URLEncoder.encode(messageBody == null ? "" : messageBody, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return "sms:" + (fullPhone == null ? "" : fullPhone) + "?body=" + encoded;
    }

    @Override
    public DispatchResponse dispatchViaProvider(String toPhone, String messageBody, String templateId) {
        String twilioSid = EnvLoader.get("TWILIO_ACCOUNT_SID");
        String twilioToken = EnvLoader.get("TWILIO_AUTH_TOKEN");
        String twilioFrom = EnvLoader.get("TWILIO_FROM_NUMBER");
        String msg91Key = EnvLoader.get("MSG91_AUTH_KEY");
        String msg91Sender = EnvLoader.getOrDefault("MSG91_SENDER_ID", "MEDBRG");

        if (twilioSid != null && twilioToken != null && twilioFrom != null) {
            try {
                String form = "To=" + URLEncoder.encode(toPhone, StandardCharsets.UTF_8)
                        + "&From=" + URLEncoder.encode(twilioFrom, StandardCharsets.UTF_8)
                        + "&Body=" + URLEncoder.encode(messageBody, StandardCharsets.UTF_8);
                String auth = Base64.getEncoder().encodeToString((twilioSid + ":" + twilioToken).getBytes(StandardCharsets.UTF_8));
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + twilioSid + "/Messages.json"))
                        .timeout(Duration.ofSeconds(15))
                        .header("Authorization", "Basic " + auth)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(form))
                        .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                boolean ok = resp.statusCode() >= 200 && resp.statusCode() < 300;
                return new DispatchResponse(ok, "twilio", true, ok ? "Sent" : "Failed",
                        ok ? null : "Twilio HTTP " + resp.statusCode(), resp.body());
            } catch (Exception ex) {
                return new DispatchResponse(false, "twilio", true, "Failed", ex.getMessage(), null);
            }
        }

        if (msg91Key != null) {
            try {
                String payload = JsonCodec.stringify(Map.of(
                        "sender", msg91Sender,
                        "mobiles", toPhone.replaceAll("[^0-9]", ""),
                        "message", messageBody
                ));
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.msg91.com/api/v2/sendsms"))
                        .timeout(Duration.ofSeconds(15))
                        .header("authkey", msg91Key)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                boolean ok = resp.statusCode() >= 200 && resp.statusCode() < 300;
                return new DispatchResponse(ok, "msg91", true, ok ? "Sent" : "Failed",
                        ok ? null : "MSG91 HTTP " + resp.statusCode(), resp.body());
            } catch (Exception ex) {
                return new DispatchResponse(false, "msg91", true, "Failed", ex.getMessage(), null);
            }
        }

        return new DispatchResponse(
                false,
                "sms_gateway",
                false,
                "Failed",
                "SMS provider keys (TWILIO_ACCOUNT_SID/TWILIO_AUTH_TOKEN/TWILIO_FROM_NUMBER or MSG91_AUTH_KEY) are not set in environment variables.",
                null
        );
    }
}
