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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * WhatsApp Business Cloud API + wa.me deep-link channel implementation.
 */
public class WhatsAppChannel implements NotificationChannel {
    private final HttpClient httpClient;

    public WhatsAppChannel() {
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public ChannelType getChannelType() {
        return ChannelType.WHATSAPP;
    }

    @Override
    public String buildDeepLink(String fullPhone, String messageBody) {
        String digits = fullPhone == null ? "" : fullPhone.replaceAll("[^0-9]", "");
        String encoded = URLEncoder.encode(messageBody == null ? "" : messageBody, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return "https://wa.me/" + digits + "?text=" + encoded;
    }

    @Override
    public DispatchResponse dispatchViaProvider(String toPhone, String messageBody, String templateId) {
        String phoneNumberId = EnvLoader.get("WHATSAPP_PHONE_NUMBER_ID");
        String accessToken = EnvLoader.get("WHATSAPP_ACCESS_TOKEN");
        if (phoneNumberId == null || accessToken == null) {
            return new DispatchResponse(
                    false,
                    "whatsapp_cloud_api",
                    false,
                    "Failed",
                    "WhatsApp Business Cloud API keys (WHATSAPP_PHONE_NUMBER_ID, WHATSAPP_ACCESS_TOKEN) are not set in environment variables.",
                    null
            );
        }

        try {
            String digits = toPhone.replaceAll("[^0-9]", "");
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("messaging_product", "whatsapp");
            body.put("to", digits);
            body.put("type", "text");
            body.put("text", Map.of("body", messageBody));

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://graph.facebook.com/v20.0/" + phoneNumberId + "/messages"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JsonCodec.stringify(body)))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            boolean ok = resp.statusCode() >= 200 && resp.statusCode() < 300;
            return new DispatchResponse(ok, "whatsapp_cloud_api", true, ok ? "Sent" : "Failed",
                    ok ? null : "HTTP " + resp.statusCode(), resp.body());
        } catch (Exception ex) {
            return new DispatchResponse(false, "whatsapp_cloud_api", true, "Failed", ex.getMessage(), null);
        }
    }
}
