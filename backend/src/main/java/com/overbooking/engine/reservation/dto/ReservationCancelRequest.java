package com.overbooking.engine.reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationCancelRequest(
        @NotNull @Positive
        Long userId
) {
}
