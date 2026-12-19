package com.overbooking.engine.flight.service;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.dto.FlightCreateRequest;
import com.overbooking.engine.flight.dto.FlightResponse;
import com.overbooking.engine.flight.dto.FlightSearchRequest;
import com.overbooking.engine.flight.repository.FlightRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FlightService {

    private final FlightRepository flightRepository;

    @Transactional
    public FlightResponse create(FlightCreateRequest request) {
        if (flightRepository.existsByFlightNumberAndDepartureAt(request.flightNumber(), request.departureAt())) {
            throw new BusinessException(ErrorCode.DUPLICATE_FLIGHT);
        }
        Flight flight = flightRepository.save(request.toEntity());
        return FlightResponse.from(flight);
    }

    public FlightResponse get(Long id) {
        Flight flight = flightRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.FLIGHT_NOT_FOUND));
        return FlightResponse.from(flight);
    }

    public List<FlightResponse> search(FlightSearchRequest request) {
        LocalDateTime from = request.date().atStartOfDay();
        LocalDateTime to = from.plusDays(1);
        return flightRepository.search(request.origin(), request.destination(), from, to).stream()
                .map(FlightResponse::from)
                .toList();
    }
}