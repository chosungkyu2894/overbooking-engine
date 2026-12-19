package com.overbooking.engine.flight.dto;

import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.domain.FlightStatus;

import java.time.LocalDateTime;

public record FlightResponse(
        Long id,
        String flightNumber,
        String origin,
        String destination,
        LocalDateTime departureAt,
        LocalDateTime arrivalAt,
        int capacity,
        int bookingLimit,
        int reservedCount,
        FlightStatus status
) {
    public static FlightResponse from(Flight flight) {
        return new FlightResponse(
                flight.getId(),
                flight.getFlightNumber(),
                flight.getOrigin(),
                flight.getDestination(),
                flight.getDepartureAt(),
                flight.getArrivalAt(),
                flight.getCapacity(),
                flight.getBookingLimit(),
                flight.getReservedCount(),
                flight.getStatus()
        );
    }
}