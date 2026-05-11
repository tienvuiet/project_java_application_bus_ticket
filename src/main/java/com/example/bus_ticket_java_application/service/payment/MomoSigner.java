package com.example.bus_ticket_java_application.service.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public class MomoSigner {

    public static String hmacSha256(String data, String secretKey) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");

            SecretKeySpec keySpec = new SecretKeySpec(
                    secretKey.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            hmac.init(keySpec);

            byte[] hash = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Không thể tạo chữ ký MoMo", e);
        }
    }
}