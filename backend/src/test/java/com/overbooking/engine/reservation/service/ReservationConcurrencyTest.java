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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 판매 한도 110석 항공편에 서로 다른 사용자가 동시에 예약한다.
 * DB 락만 쓴 경우(ReservationService)와 Redis 게이트를 앞에 둔 경우(ReservationFacade)를 같은 조건으로 비교한다.
 * 기대: 어느 쪽이든 정확히 110건만 성공하고 나머지는 SOLD_OUT.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReservationConcurrencyTest {

    private static final int CAPACITY = 100;          // 판매 한도 110
    private static final int THREAD_POOL_SIZE = 32;   // 동시에 실행되는 스레드 수

    @Autowired
    ReservationService reservationService;

    @Autowired
    ReservationFacade reservationFacade;              //  Redis 게이트를 거치는 입구

    @Autowired
    FlightRepository flightRepository;

    @Autowired
    ReservationRepository reservationRepository;

    @Autowired
    StringRedisTemplate redisTemplate;                //  Redis 카운터 확인·정리용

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
        redisTemplate.delete(counterKey());
    }

    //  같은 테스트를 조건 4가지로 실행한다.
    @ParameterizedTest(name = "요청 {0}건, Redis 사용 = {1}")
    @CsvSource({
            "200, false",
            "200, true",
            "1000, false",
            "1000, true"
    })
    void concurrentReservations(int requestCount, boolean useRedis) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        CountDownLatch ready = new CountDownLatch(1);              // 출발 신호
        CountDownLatch done = new CountDownLatch(requestCount);    // 전원 도착 확인

        AtomicInteger success = new AtomicInteger();
        AtomicInteger soldOut = new AtomicInteger();
        AtomicInteger otherError = new AtomicInteger();

        for (int i = 1; i <= requestCount; i++) {
            long userId = i;
            executor.submit(() -> {
                try {
                    ready.await();
                    ReservationCreateRequest request = new ReservationCreateRequest(userId, flight.getId());
                    if (useRedis) {                                    //  입구만 바꿔서 비교
                        reservationFacade.reserve("key-" + userId, request);
                    } else {
                        reservationService.reserve("key-" + userId, request);
                    }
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
        ready.countDown();                          // 전원 동시에 출발
        done.await(120, TimeUnit.SECONDS);          //  1000건을 고려해 60초 → 120초
        long elapsed = System.currentTimeMillis() - start;
        executor.shutdown();

        int reservedCount = flightRepository.findById(flight.getId()).orElseThrow().getReservedCount();
        long reservationRows = reservationRepository.count();

        System.out.printf("""
                ===== 동시 예약 결과 (%s) =====
                요청 수          : %d
                판매 한도        : %d
                성공 응답        : %d
                SOLD_OUT        : %d
                기타 에러        : %d
                예약 행 수(DB)   : %d
                reserved_count  : %d
                소요 시간        : %d ms
                ==========================
                %n""", useRedis ? "Redis + DB 락" : "DB 락만", requestCount,
                flight.getBookingLimit(), success.get(), soldOut.get(), otherError.get(),
                reservationRows, reservedCount, elapsed);

        assertThat(reservationRows).as("실제로 생성된 예약 수").isEqualTo(flight.getBookingLimit());
        assertThat(reservedCount).as("항공편의 예약 수 카운터").isEqualTo(flight.getBookingLimit());
        assertThat(success.get()).isEqualTo(flight.getBookingLimit());
        assertThat(soldOut.get()).isEqualTo(requestCount - flight.getBookingLimit());

        if (useRedis) {                             //  Redis 카운터도 정확히 0까지만 내려갔는지
            assertThat(redisTemplate.opsForValue().get(counterKey())).as("Redis 남은 좌석").isEqualTo("0");
        }
    }

    private String counterKey() {
        return "flight:" + flight.getId() + ":remaining";
    }
}