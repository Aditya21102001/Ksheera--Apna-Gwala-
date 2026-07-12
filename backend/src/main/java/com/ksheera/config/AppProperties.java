package com.ksheera.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed binding for the {@code app.*} configuration tree.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Cors cors,
        Jwt jwt,
        Razorpay razorpay,
        Firebase firebase,
        WhatsApp whatsapp,
        Ai ai,
        Farm farm
) {
    public record Cors(String allowedOrigins) {}

    public record Jwt(String secret, long accessTtlMinutes, long refreshTtlDays) {}

    public record Razorpay(String keyId, String keySecret, String webhookSecret, String currency) {}

    public record Firebase(String credentialsPath) {}

    public record WhatsApp(String phoneNumberId, String accessToken, String apiBase) {}

    public record Ai(String baseUrl) {}

    public record Farm(String name, double latitude, double longitude, String address) {}
}
