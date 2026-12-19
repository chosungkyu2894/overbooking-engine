package com.overbooking.engine.flight;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    boolean existsByFlightNumberAndDepartureAt(String flightNumber, LocalDateTime departureAt);
}
