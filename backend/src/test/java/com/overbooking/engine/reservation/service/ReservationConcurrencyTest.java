package com.overbooking.engine.reservation.service;

import com.overbooking.engine.TestcontainersConfiguration;
import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.repository.FlightRepository;
import com.overbooking.engine.reservation.dto.ReservationCreateRequest;
import com.overbooking.engine.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 판매 한도 110석 항공편에 서로 다른 사용자 200명이 동시에 예약한다.
 * 기대: 정확히 110건만 성공하고, 나머지 90건은 SOLD_OUT.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReservationConcurrencyTest {

    private static final int CAPACITY = 100;          // 판매 한도 110
    private static final int REQUEST_COUNT = 200;     // 동시 요청 수
    private static final int THREAD_POOL_SIZE = 32;   // 동시에 실행되는 스레드 수

    @Autowired
    ReservationService reservationService;

    @Autowired
    FlightRepository flightRepository;

    @Autowired
    ReservationRepository reservationRepository;

    Flight flight;

    @BeforeEach
    void setUp() {
        LocalDateTime departure = LocalDateTime.of(2027, 1, 10, 9, 0);
        flight = flightRepository.save(
                new Flight("KE1201", "GMP", "CJU", departure, departure.plusHours(1), CAPACITY));
    }

    @AfterEach
    void tearDown() {
        reservationRepository.deleteAllInBatch();
        flightRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("200명이 동시에 예약해도 판매 한도(110)를 넘겨 팔지 않는다")
    void concurrentReservations() throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        CountDownLatch ready = new CountDownLatch(1);              // 출발 신호
        CountDownLatch done = new CountDownLatch(REQUEST_COUNT);   // 전원 도착 확인

        AtomicInteger success = new AtomicInteger();
        AtomicInteger soldOut = new AtomicInteger();
        AtomicInteger otherError = new AtomicInteger();

        for (int i = 1; i <= REQUEST_COUNT; i++) {
            long userId = i;
            executor.submit(() -> {
                try {
                    ready.await();
                    reservationService.reserve("key-" + userId,
                            new ReservationCreateRequest(userId, flight.getId()));
                    success.incrementAndGet();
                } catch (BusinessException e) {
                    if (e.getErrorCode() == ErrorCode.SOLD_OUT) {
                        soldOut.incrementAndGet();
                    } else {
                        otherError.incrementAndGet();
                    }
                } catch (Exception e) {
                    otherError.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }

        long start = System.currentTimeMillis();
        ready.countDown();                          // 200개 요청 동시에 출발
        done.await(60, TimeUnit.SECONDS);
        long elapsed = System.currentTimeMillis() - start;
        executor.shutdown();

        int reservedCount = flightRepository.findById(flight.getId()).orElseThrow().getReservedCount();
        long reservationRows = reservationRepository.count();

        System.out.printf("""
                ===== 동시 예약 결과 =====
                판매 한도        : %d
                성공 응답        : %d
                SOLD_OUT        : %d
                기타 에러        : %d
                예약 행 수(DB)   : %d
                reserved_count  : %d
                소요 시간        : %d ms
                ==========================
                %n""", flight.getBookingLimit(), success.get(), soldOut.get(), otherError.get(),
                reservationRows, reservedCount, elapsed);

        assertThat(reservationRows).as("실제로 생성된 예약 수").isEqualTo(flight.getBookingLimit());
        assertThat(reservedCount).as("항공편의 예약 수 카운터").isEqualTo(flight.getBookingLimit());
        assertThat(success.get()).isEqualTo(flight.getBookingLimit());
        assertThat(soldOut.get()).isEqualTo(REQUEST_COUNT - flight.getBookingLimit());
    }
}
