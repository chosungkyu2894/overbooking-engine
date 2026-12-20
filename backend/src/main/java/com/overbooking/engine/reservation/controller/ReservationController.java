package com.overbooking.engine.reservation.controller;

import com.overbooking.engine.reservation.dto.ReservationCancelRequest;
import com.overbooking.engine.reservation.dto.ReservationCreateRequest;
import com.overbooking.engine.reservation.dto.ReservationResponse;
import com.overbooking.engine.reservation.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping("/api/reservations")
    public ResponseEntity<ReservationResponse> reserve(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ReservationCreateRequest request) {
        ReservationResponse response = reservationService.reserve(idempotencyKey, request);
        return ResponseEntity
                .created(URI.create("/api/reservations/" + response.id()))
                .body(response);
    }

    @PostMapping("/api/reservations/{id}/cancel")
    public ReservationResponse cancel(@PathVariable Long id,
                                      @Valid @RequestBody ReservationCancelRequest request) {
        return reservationService.cancel(id, request.userId());
    }

    @GetMapping("/api/users/{userId}/reservations")
    public List<ReservationResponse> findByUser(@PathVariable Long userId) {
        return reservationService.findByUser(userId);
    }
}
