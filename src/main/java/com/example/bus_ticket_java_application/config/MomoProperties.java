package com.example.bus_ticket_java_application.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "momo")
public record MomoProperties(
        String endpoint,
        String partnerCode,
        String accessKey,
        String secretKey,
        String redirectUrl,
        String ipnUrl
) {
}