package com.overbooking.engine.reservation.service;

import com.overbooking.engine.TestcontainersConfiguration;
import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.repository.FlightRepository;
import com.overbooking.engine.reservation.domain.ReservationStatus;
import com.overbooking.engine.reservation.dto.ReservationCreateRequest;
import com.overbooking.engine.reservation.dto.ReservationResponse;
import com.overbooking.engine.reservation.infra.SeatCounter;
import com.overbooking.engine.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.GenericContainer;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReservationRedisFailureTest {

    @Autowired
    ReservationFacade reservationFacade;

    @Autowired
    SeatCounter seatCounter;

    @Autowired
    FlightRepository flightRepository;

    @Autowired
    ReservationRepository reservationRepository;

    @Autowired
    GenericContainer<?> redisContainer;

    Flight flight;

    @BeforeEach
    void setUp() {
        LocalDateTime departure = LocalDateTime.of(2027, 1, 10, 9, 0);
        flight = flightRepository.save(
                new Flight("KE1201", "GMP", "CJU", departure, departure.plusHours(1), 100));

        // 정상 연결된 상태에서 Redis가 멈추는 상황을 만든다.
        seatCounter.initIfAbsent(flight.getId(), flight.getBookingLimit());
        redisContainer.getDockerClient().pauseContainerCmd(redisContainer.getContainerId()).exec();
    }

    @AfterEach
    void tearDown() {
        redisContainer.getDockerClient().unpauseContainerCmd(redisContainer.getContainerId()).exec();
        reservationRepository.deleteAllInBatch();
        flightRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("Redis가 응답하지 않아도 DB 락으로 예약을 처리한다")
    void reserveWhenRedisIsDown() {
        long start = System.currentTimeMillis();
        ReservationResponse response = reservationFacade.reserve("key-1",
                new ReservationCreateRequest(1L, flight.getId()));
        long elapsed = System.currentTimeMillis() - start;

        assertThat(response.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(flightRepository.findById(flight.getId()).orElseThrow().getReservedCount()).isEqualTo(1);
        assertThat(elapsed).as("소요 시간(ms)").isLessThan(5_000);
    }
}