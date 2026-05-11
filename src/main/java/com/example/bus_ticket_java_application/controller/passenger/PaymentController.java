package com.example.bus_ticket_java_application.controller.passenger;

import com.example.bus_ticket_java_application.model.dto.momo.MomoCreateResponse;
import com.example.bus_ticket_java_application.model.dto.momo.MomoIpnRequest;
import com.example.bus_ticket_java_application.model.entity.Enums;
import com.example.bus_ticket_java_application.model.entity.Ticket;
import com.example.bus_ticket_java_application.model.entity.Trip;
import com.example.bus_ticket_java_application.service.TicketService;
import com.example.bus_ticket_java_application.service.payment.MomoPaymentService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/passenger")
@RequiredArgsConstructor
public class PaymentController {

    private final TicketService ticketService;
    private final MomoPaymentService momoPaymentService;

    @GetMapping("/payment")
    public String payment(
            @RequestParam String tickets,
            HttpSession session,
            Model model) {

        Object username = session.getAttribute("userLogin");
        if (username == null) {
            return "redirect:/auth/login";
        }

        model.addAttribute("username", username);

        List<String> ticketCodes = List.of(tickets.split(","));
        List<Ticket> ticketsList = ticketService.getTicketsByCodes(ticketCodes);

        if (ticketsList.isEmpty()) {
            return "redirect:/home";
        }

        model.addAttribute("tickets", ticketsList);

        Ticket first = ticketsList.get(0);
        Trip trip = first.getTrip();
        model.addAttribute("trip", trip);

        List<String> seatNumbers = ticketsList.stream()
                .map(t -> t.getSeat() != null ? t.getSeat().getSeatNumber() : "?")
                .toList();

        model.addAttribute("seatNumbers", seatNumbers);
        model.addAttribute("seatCount", ticketsList.size());

        BigDecimal pricePerSeat = trip.getPrice();
        BigDecimal totalPrice = pricePerSeat.multiply(BigDecimal.valueOf(ticketsList.size()));

        model.addAttribute("pricePerSeat", pricePerSeat);
        model.addAttribute("totalPrice", totalPrice);

        model.addAttribute("passengerName", first.getFullName());
        model.addAttribute("passengerPhone", first.getPhone());
        model.addAttribute("passengerEmail", first.getEmail());

        model.addAttribute("paymentMethods", Enums.PaymentMethod.values());

        return "passenger/payment";
    }

    @PostMapping("/confirm-payment")
    public String confirmPayment(
            @RequestParam String paymentMethod,
            @RequestParam List<String> ticketCodes,
            HttpSession session,
            Model model) {

        Object username = session.getAttribute("userLogin");
        if (username == null) {
            return "redirect:/auth/login";
        }

        Enums.PaymentMethod method;
        try {
            method = Enums.PaymentMethod.valueOf(paymentMethod);
        } catch (IllegalArgumentException e) {
            return "redirect:/passenger/payment?tickets=" + String.join(",", ticketCodes);
        }

        List<Ticket> tickets = ticketService.getTicketsByCodes(ticketCodes);
        if (tickets.isEmpty()) {
            return "redirect:/home";
        }

        if (method == Enums.PaymentMethod.MoMo) {
            MomoCreateResponse momoResponse = momoPaymentService.createPayment(tickets);

            if (momoResponse.resultCode() != null && momoResponse.resultCode() == 0) {
                return "redirect:" + momoResponse.payUrl();
            }

            model.addAttribute("error", "Không thể tạo thanh toán MoMo: " + momoResponse.message());
            return "redirect:/passenger/payment?tickets=" + String.join(",", ticketCodes);
        }

        // CASH: giữ nguyên vé PENDING, chờ nhân viên xác nhận
        model.addAttribute("username", username);
        model.addAttribute("ticketCodes", ticketCodes);
        model.addAttribute("tickets", tickets);
        model.addAttribute("paymentMethod", method);
        model.addAttribute("message", "Đặt vé thành công! Vui lòng chờ nhân viên xác nhận.");

        return "passenger/payment-success";
    }

    @PostMapping("/payment/momo/ipn")
    @ResponseBody
    public Map<String, Object> momoIpn(@RequestBody MomoIpnRequest ipn) {
        boolean validSignature = momoPaymentService.verifyIpnSignature(ipn);

        if (!validSignature) {
            return Map.of(
                    "resultCode", 1,
                    "message", "Invalid signature"
            );
        }

        if (ipn.resultCode() == 0) {
            List<String> ticketCodes = momoPaymentService.extractTicketCodesFromExtraData(ipn.extraData());
            ticketService.confirmMomoPayment(ticketCodes, ipn.amount(), ipn.transId());

            return Map.of(
                    "resultCode", 0,
                    "message", "MoMo payment confirmed"
            );
        }

        return Map.of(
                "resultCode", 0,
                "message", "MoMo payment failed or cancelled"
        );
    }

    @GetMapping("/payment/momo/return")
    public String momoReturn(@RequestParam Map<String, String> params, Model model) {
        model.addAttribute("message", "Hệ thống đã nhận kết quả thanh toán MoMo. Vui lòng kiểm tra trạng thái vé.");
        model.addAttribute("momoParams", params);

        return "passenger/payment-success";
    }
}