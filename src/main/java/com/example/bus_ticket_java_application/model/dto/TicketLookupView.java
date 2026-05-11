package com.example.bus_ticket_java_application.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface TicketLookupView {
    String getTicketCode();
    String getFullName();
    String getPhone();
    LocalDateTime getBookedAt();
    String getLicensePlate();
    String getBusType();
    String getDriverName();

    String getDepartureName();
    String getArrivalName();
    LocalDateTime getDepartureDatetime();

    String getSeatNumber();
    BigDecimal getTotalPrice();
    String getStatus();
    default boolean isCanCancel() {
        if (!"PENDING".equals(getStatus())) return false;
        if (getBookedAt() == null) return true;
        return LocalDateTime.now().isBefore(getBookedAt().plusHours(12));
    }
    String toString();
}