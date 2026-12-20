package com.overbooking.engine.flight.repository;

import com.overbooking.engine.flight.domain.Flight;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    boolean existsByFlightNumberAndDepartureAt(String flightNumber, LocalDateTime departureAt);

    @Query("""
            select f from Flight f
            where f.origin = :origin
              and f.destination = :destination
              and f.departureAt >= :from
              and f.departureAt < :to
            order by f.departureAt
            """)
    List<Flight> search(String origin, String destination, LocalDateTime from, LocalDateTime to);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Flight f where f.id = :id")
    Optional<Flight> findByIdForUpdate(Long id);
}
