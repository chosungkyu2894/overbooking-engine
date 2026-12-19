package com.overbooking.engine.flight.controller;

import com.overbooking.engine.flight.dto.FlightCreateRequest;
import com.overbooking.engine.flight.dto.FlightResponse;
import com.overbooking.engine.flight.dto.FlightSearchRequest;
import com.overbooking.engine.flight.service.FlightService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class FlightController {

    private final FlightService flightService;

    @PostMapping("/api/admin/flights")
    public ResponseEntity<FlightResponse> create(@Valid @RequestBody FlightCreateRequest request) {
        FlightResponse response = flightService.create(request);
        return ResponseEntity
                .created(URI.create("/api/flights/" + response.id()))
                .body(response);
    }

    @GetMapping("/api/flights")
    public List<FlightResponse> search(@Valid @ModelAttribute FlightSearchRequest request) {
        return flightService.search(request);
    }


    @GetMapping("/api/flights/{id}")
    public FlightResponse get(@PathVariable Long id) {
        return flightService.get(id);
    }
}