package com.ksheera.notification.channel;

import com.ksheera.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Sends messages via the WhatsApp Cloud API (Meta Graph API).
 * <p>Text messages only work inside the 24-hour customer-service window; business-initiated
 * messages (e.g. promotions) must use a pre-approved template — see {@link #sendTemplate}.
 */
@Component
public class WhatsAppSender {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppSender.class);

    private final RestClient client;
    private final AppProperties.WhatsApp config;
    private final boolean enabled;

    public WhatsAppSender(RestClient.Builder builder, AppProperties props) {
        this.config = props.whatsapp();
        this.enabled = StringUtils.hasText(config.accessToken()) && StringUtils.hasText(config.phoneNumberId());
        this.client = builder
                .baseUrl(config.apiBase())
                .build();
    }

    public void sendText(String toPhoneE164, String message) {
        if (!enabled) {
            log.debug("[whatsapp:disabled] {} -> {}", message, toPhoneE164);
            return;
        }
        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "to", normalize(toPhoneE164),
                "type", "text",
                "text", Map.of("preview_url", false, "body", message));
        post(body);
    }

    /** Send a pre-approved template message (required for promotions/business-initiated). */
    public void sendTemplate(String toPhoneE164, String templateName, String langCode, List<String> bodyParams) {
        if (!enabled) {
            log.debug("[whatsapp:disabled] template {} -> {}", templateName, toPhoneE164);
            return;
        }
        List<Map<String, String>> params = bodyParams.stream()
                .map(p -> Map.of("type", "text", "text", p)).toList();
        Map<String, Object> template = Map.of(
                "name", templateName,
                "language", Map.of("code", langCode),
                "components", List.of(Map.of("type", "body", "parameters", params)));
        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "to", normalize(toPhoneE164),
                "type", "template",
                "template", template);
        post(body);
    }

    private void post(Map<String, Object> body) {
        try {
            client.post()
                    .uri("/{phoneId}/messages", config.phoneNumberId())
                    .header("Authorization", "Bearer " + config.accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("WhatsApp send failed: {}", e.getMessage());
        }
    }

    private String normalize(String phone) {
        return phone == null ? null : phone.replaceAll("[^0-9]", "");
    }
}
