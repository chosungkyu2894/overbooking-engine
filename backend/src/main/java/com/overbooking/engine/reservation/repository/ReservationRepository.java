package com.overbooking.engine.reservation.repository;

import com.overbooking.engine.reservation.domain.Reservation;
import com.overbooking.engine.reservation.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    boolean existsByUserIdAndFlightIdAndStatusIn(Long userId, Long flightId, Collection<ReservationStatus> statuses);

    @Query("""
            select r from Reservation r
            join fetch r.flight
            where r.userId = :userId
            order by r.createdAt desc
            """)
    List<Reservation> findAllWithFlightByUserId(Long userId);
}
