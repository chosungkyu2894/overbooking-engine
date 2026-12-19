package com.overbooking.engine.flight;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}