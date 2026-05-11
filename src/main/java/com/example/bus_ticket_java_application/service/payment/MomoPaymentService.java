package com.example.bus_ticket_java_application.service.payment;


import com.example.bus_ticket_java_application.config.MomoProperties;
import com.example.bus_ticket_java_application.model.dto.momo.MomoCreateResponse;
import com.example.bus_ticket_java_application.model.dto.momo.MomoIpnRequest;
import com.example.bus_ticket_java_application.model.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MomoPaymentService {

    private final MomoProperties momoProperties;
    private final RestTemplate restTemplate = new RestTemplate();

    public MomoCreateResponse createPayment(List<Ticket> tickets) {
        if (tickets == null || tickets.isEmpty()) {
            throw new IllegalArgumentException("Danh sách vé trống");
        }

        List<String> ticketCodes = tickets.stream()
                .map(Ticket::getTicketCode)
                .toList();

        Ticket firstTicket = tickets.get(0);

        BigDecimal totalPrice = firstTicket.getTrip().getPrice()
                .multiply(BigDecimal.valueOf(tickets.size()));

        long amount = totalPrice
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();

        String requestType = "captureWallet";
        String requestId = UUID.randomUUID().toString().replace("-", "");
        String orderId = "BT" + System.currentTimeMillis();

        String orderInfo = "Thanh toan ve xe: " + String.join(",", ticketCodes);

        String extraJson = "{\"tickets\":\"" + String.join(",", ticketCodes) + "\"}";
        String extraData = Base64.getEncoder()
                .encodeToString(extraJson.getBytes(StandardCharsets.UTF_8));

        String rawSignature =
                "accessKey=" + momoProperties.accessKey() +
                        "&amount=" + amount +
                        "&extraData=" + extraData +
                        "&ipnUrl=" + momoProperties.ipnUrl() +
                        "&orderId=" + orderId +
                        "&orderInfo=" + orderInfo +
                        "&partnerCode=" + momoProperties.partnerCode() +
                        "&redirectUrl=" + momoProperties.redirectUrl() +
                        "&requestId=" + requestId +
                        "&requestType=" + requestType;

        String signature = MomoSigner.hmacSha256(rawSignature, momoProperties.secretKey());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", momoProperties.partnerCode());
        body.put("requestType", requestType);
        body.put("ipnUrl", momoProperties.ipnUrl());
        body.put("redirectUrl", momoProperties.redirectUrl());
        body.put("orderId", orderId);
        body.put("amount", amount);
        body.put("orderInfo", orderInfo);
        body.put("requestId", requestId);
        body.put("extraData", extraData);
        body.put("signature", signature);
        body.put("lang", "vi");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<MomoCreateResponse> response = restTemplate.exchange(
                momoProperties.endpoint(),
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                MomoCreateResponse.class
        );

        return Objects.requireNonNull(response.getBody());
    }

    public boolean verifyIpnSignature(MomoIpnRequest ipn) {
        String extraData = ipn.extraData() == null ? "" : ipn.extraData();

        String rawSignature =
                "accessKey=" + momoProperties.accessKey() +
                        "&amount=" + ipn.amount() +
                        "&extraData=" + extraData +
                        "&message=" + ipn.message() +
                        "&orderId=" + ipn.orderId() +
                        "&orderInfo=" + ipn.orderInfo() +
                        "&orderType=" + ipn.orderType() +
                        "&partnerCode=" + ipn.partnerCode() +
                        "&payType=" + ipn.payType() +
                        "&requestId=" + ipn.requestId() +
                        "&responseTime=" + ipn.responseTime() +
                        "&resultCode=" + ipn.resultCode() +
                        "&transId=" + ipn.transId();

        String expectedSignature = MomoSigner.hmacSha256(
                rawSignature,
                momoProperties.secretKey()
        );

        return expectedSignature.equalsIgnoreCase(ipn.signature());
    }

    public List<String> extractTicketCodesFromExtraData(String extraData) {
        try {
            String json = new String(
                    Base64.getDecoder().decode(extraData),
                    StandardCharsets.UTF_8
            );

            // json dạng: {"tickets":"TCK1,TCK2"}
            String tickets = json
                    .replace("{\"tickets\":\"", "")
                    .replace("\"}", "");

            return Arrays.stream(tickets.split(","))
                    .filter(s -> !s.isBlank())
                    .toList();

        } catch (Exception e) {
            throw new IllegalArgumentException("extraData MoMo không hợp lệ", e);
        }
    }
}