package com.overbooking.engine.reservation.service;

import com.overbooking.engine.TestcontainersConfiguration;
import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.repository.FlightRepository;
import com.overbooking.engine.reservation.domain.ReservationStatus;
import com.overbooking.engine.reservation.dto.ReservationCreateRequest;
import com.overbooking.engine.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReservationRaceTest {

    private static final int USERS = 30;

    @Autowired
    ReservationFacade reservationFacade;

    @Autowired
    FlightRepository flightRepository;

    @Autowired
    ReservationRepository reservationRepository;

    @Autowired
    StringRedisTemplate redisTemplate;

    Flight flight;

    @BeforeEach
    void setUp() {
        LocalDateTime departure = LocalDateTime.of(2027, 1, 10, 9, 0);
        flight = flightRepository.save(
                new Flight("KE1201", "GMP", "CJU", departure, departure.plusHours(1), 100));
    }

    @AfterEach
    void tearDown() {
        reservationRepository.deleteAllInBatch();
        flightRepository.deleteAllInBatch();
        redisTemplate.delete(counterKey());
    }

    @Test
    @DisplayName("한 사람이 다른 키로 동시에 두 번 예약하면 한 번만 성공한다")
    void differentKeys() throws InterruptedException {
        List<Runnable> tasks = new ArrayList<>();
        for (long userId = 1; userId <= USERS; userId++) {
            long id = userId;
            tasks.add(() -> reserve("a-" + id, id));
            tasks.add(() -> reserve("b-" + id, id));
        }
        assertThat(runAll(tasks)).isEqualTo(USERS);
        assertCounts(USERS);
    }

    @Test
    @DisplayName("같은 키로 동시에 두 번 요청하면 둘 다 성공하고 좌석은 하나만 쓴다")
    void sameKey() throws InterruptedException {
        List<Runnable> tasks = new ArrayList<>();
        for (long userId = 1; userId <= USERS; userId++) {
            long id = userId;
            tasks.add(() -> reserve("a-" + id, id));
            tasks.add(() -> reserve("a-" + id, id));
        }
        assertThat(runAll(tasks)).isEqualTo(USERS * 2);
        assertCounts(USERS);
    }

    @Test
    @DisplayName("취소와 예약이 동시에 일어나도 예약 수가 맞는다")
    void cancelWhileReserving() throws InterruptedException {
        List<Runnable> tasks = new ArrayList<>();
        for (long userId = 1; userId <= USERS; userId++) {
            long id = userId;
            long reservationId = reserve("a-" + id, id);
            tasks.add(() -> reservationFacade.cancel(reservationId, id));
            tasks.add(() -> reserve("b-" + id, 1000 + id));
        }
        assertThat(runAll(tasks)).isEqualTo(USERS * 2);
        assertCounts(USERS);
    }

    @Test
    @DisplayName("같은 예약을 동시에 두 번 취소해도 예약 수는 한 번만 줄어든다")
    void cancelTwice() throws InterruptedException {
        reserve("keep", 999);
        List<Runnable> tasks = new ArrayList<>();
        for (long userId = 1; userId <= USERS; userId++) {
            long id = userId;
            long reservationId = reserve("a-" + id, id);
            tasks.add(() -> reservationFacade.cancel(reservationId, id));
            tasks.add(() -> reservationFacade.cancel(reservationId, id));
        }
        assertThat(runAll(tasks)).isEqualTo(USERS);
        assertCounts(1);
    }

    private long reserve(String key, long userId) {
        return reservationFacade.reserve(key, new ReservationCreateRequest(userId, flight.getId())).id();
    }

    // 작업을 동시에 실행하고 성공한 개수를 돌려준다.
    private int runAll(List<Runnable> tasks) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(16);
        AtomicInteger success = new AtomicInteger();
        for (Runnable task : tasks) {
            executor.submit(() -> {
                task.run();
                success.incrementAndGet();
            });
        }
        executor.shutdown();
        assertThat(executor.awaitTermination(60, TimeUnit.SECONDS)).isTrue();
        return success.get();
    }

    // 확정 예약 행, 항공편 예약 수, Redis 남은 좌석이 서로 맞는지 확인한다.
    private void assertCounts(int expected) {
        long confirmed = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .count();
        int reservedCount = flightRepository.findById(flight.getId()).orElseThrow().getReservedCount();

        assertThat(confirmed).as("확정 예약 행").isEqualTo(expected);
        assertThat(reservedCount).as("항공편 예약 수").isEqualTo(expected);
        assertThat(redisTemplate.opsForValue().get(counterKey())).as("Redis 남은 좌석")
                .isEqualTo(String.valueOf(flight.getBookingLimit() - expected));
    }

    private String counterKey() {
        return "flight:" + flight.getId() + ":remaining";
    }
}