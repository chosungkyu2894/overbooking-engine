package com.overbooking.engine.reservation.dto;

import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.reservation.domain.Reservation;
import com.overbooking.engine.reservation.domain.ReservationStatus;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long userId,
        Long flightId,
        String flightNumber,
        String origin,
        String destination,
        LocalDateTime departureAt,
        ReservationStatus status,
        LocalDateTime createdAt,
        LocalDateTime cancelledAt
) {
    public static ReservationResponse from(Reservation reservation) {
        Flight flight = reservation.getFlight();
        return new ReservationResponse(
                reservation.getId(),
                reservation.getUserId(),
                flight.getId(),
                flight.getFlightNumber(),
                flight.getOrigin(),
                flight.getDestination(),
                flight.getDepartureAt(),
                reservation.getStatus(),
                reservation.getCreatedAt(),
                reservation.getCancelledAt()
        );
    }
}
