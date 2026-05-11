package com.example.bus_ticket_java_application.model.dto.momo;

public record MomoCreateResponse(
        String partnerCode,
        String orderId,
        String requestId,
        Long amount,
        Long responseTime,
        String message,
        Integer resultCode,
        String payUrl,
        String deeplink,
        String qrCodeUrl
) {
}