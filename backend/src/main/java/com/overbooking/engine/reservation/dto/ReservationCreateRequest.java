package com.overbooking.engine.reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationCreateRequest(
        @NotNull @Positive
        Long userId,

        @NotNull @Positive
        Long flightId
) {
}
