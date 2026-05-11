package com.example.bus_ticket_java_application.repository;

import com.example.bus_ticket_java_application.model.dto.TicketLookupView;
import com.example.bus_ticket_java_application.model.entity.Ticket;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Ticket findByTicketCode(String ticketCode);

    List<Ticket> findAllByTicketCodeIn(List<String> ticketCodes);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t FROM Ticket t
        LEFT JOIN FETCH t.seat
        WHERE t.id = :id
    """)
    Optional<Ticket> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
        SELECT
            t.ticket_code         AS ticketCode,
            t.full_name           AS fullName,
            t.phone               AS phone,
            t.booked_at           AS bookedAt,
            MAX(b.license_plate)  AS licensePlate,
            MAX(b.type)           AS busType,
            MAX(b.driver_name)    AS driverName,
            dep.name              AS departureName,
            arr.name              AS arrivalName,
            NULL                  AS duration,
            tr.departure_datetime AS departureDatetime,
            s.seat_number         AS seatNumber,
            t.total_price         AS totalPrice,
            t.status              AS status
        FROM tickets t
            JOIN trips     tr  ON t.trip_id  = tr.id
            JOIN seats     s   ON t.seat_id  = s.id
            JOIN routes    r   ON tr.route_id = r.id
            JOIN locations dep ON r.departure_location_id = dep.id
            JOIN locations arr ON r.arrival_location_id   = arr.id
            LEFT JOIN trip_buses tb ON tb.trip_id = tr.id
            LEFT JOIN buses      b  ON b.id = tb.bus_id
        WHERE t.user_id     = :userId
          AND t.ticket_code = :ticketCode
          AND t.phone       = :phone
        GROUP BY
            t.id, t.ticket_code, t.full_name, t.phone, t.booked_at,
            dep.name, arr.name, tr.departure_datetime,
            s.seat_number, t.total_price, t.status
    """, nativeQuery = true)
    Optional<TicketLookupView> lookupTicketByUserId(
            @Param("ticketCode") String ticketCode,
            @Param("phone")      String phone,
            @Param("userId")     Long userId
    );

    Page<Ticket> findByFullNameContainingIgnoreCase(String fullName, Pageable pageable);

    @Query(value = """
        SELECT
            t.ticket_code         AS ticketCode,
            t.full_name           AS fullName,
            t.phone               AS phone,
            t.booked_at           AS bookedAt,
            MAX(b.license_plate)  AS licensePlate,
            MAX(b.type)           AS busType,
            MAX(b.driver_name)    AS driverName,
            dep.name              AS departureName,
            arr.name              AS arrivalName,
            NULL                  AS duration,
            tr.departure_datetime AS departureDatetime,
            s.seat_number         AS seatNumber,
            t.total_price         AS totalPrice,
            t.status              AS status
        FROM tickets t
            JOIN trips     tr  ON t.trip_id   = tr.id
            JOIN seats     s   ON t.seat_id   = s.id
            JOIN routes    r   ON tr.route_id  = r.id
            JOIN locations dep ON r.departure_location_id = dep.id
            JOIN locations arr ON r.arrival_location_id   = arr.id
            LEFT JOIN trip_buses tb ON tb.trip_id = tr.id
            LEFT JOIN buses      b  ON b.id = tb.bus_id
        WHERE t.user_id = :userId
        GROUP BY
            t.id, t.ticket_code, t.full_name, t.phone, t.booked_at,
            dep.name, arr.name, tr.departure_datetime,
            s.seat_number, t.total_price, t.status
        ORDER BY
            FIELD(t.status, 'PAID', 'PENDING', 'CANCELLED'),
            t.booked_at DESC
    """, nativeQuery = true)
    List<TicketLookupView> findTicketViewsByUserId(@Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t FROM Ticket t
        LEFT JOIN FETCH t.seat
        WHERE t.ticketCode = :ticketCode
    """)
    Optional<Ticket> findByTicketCodeForUpdate(
            @Param("ticketCode") String ticketCode
    );
}