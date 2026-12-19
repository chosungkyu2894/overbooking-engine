package com.overbooking.engine.flight.dto;

import com.overbooking.engine.flight.domain.Flight;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record FlightCreateRequest(
        @NotBlank @Size(max = 10)
        String flightNumber,

        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "공항 코드는 대문자 3자리입니다.")
        String origin,

        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "공항 코드는 대문자 3자리입니다.")
        String destination,

        @NotNull @Future
        LocalDateTime departureAt,

        @NotNull
        LocalDateTime arrivalAt,

        @NotNull @Positive
        Integer capacity
) {
    public Flight toEntity() {
        return new Flight(flightNumber, origin, destination, departureAt, arrivalAt, capacity);
    }
}