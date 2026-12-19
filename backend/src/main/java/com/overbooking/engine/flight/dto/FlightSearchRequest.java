package com.overbooking.engine.flight.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record FlightSearchRequest(
        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "공항 코드는 대문자 3자리입니다.")
        String origin,

        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "공항 코드는 대문자 3자리입니다.")
        String destination,

        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate date
) {
}