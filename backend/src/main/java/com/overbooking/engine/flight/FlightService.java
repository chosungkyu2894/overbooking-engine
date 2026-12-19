package com.overbooking.engine.flight;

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
        Flight flight = flightRepository.save(request.toEntity());
        return FlightResponse.from(flight);
    }

    public FlightResponse get(Long id) {
        Flight flight = flightRepository.findById(id).orElseThrow();
        return FlightResponse.from(flight);
    }
}