package com.overbooking.engine.flight.repository;

import com.overbooking.engine.flight.domain.Flight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    boolean existsByFlightNumberAndDepartureAt(String flightNumber, LocalDateTime departureAt);
}
