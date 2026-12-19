package com.overbooking.engine.flight;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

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

    @GetMapping("/api/flights/{id}")
    public FlightResponse get(@PathVariable Long id) {
        return flightService.get(id);
    }
}