package com.overbooking.engine.reservation.service;

import com.overbooking.engine.TestcontainersConfiguration;
import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.repository.FlightRepository;
import com.overbooking.engine.reservation.domain.ReservationStatus;
import com.overbooking.engine.reservation.dto.ReservationCreateRequest;
import com.overbooking.engine.reservation.dto.ReservationResponse;
import com.overbooking.engine.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 실제 MySQL(Testcontainers)에 붙여서 서비스 → 리포지토리 → DB 전체를 확인한다.
 * 테스트 메서드에 @Transactional 을 붙이지 않는다:
 * 서비스의 트랜잭션이 실제로 커밋돼야 변경 감지(UPDATE)까지 검증되고,
 * 다음 단계의 동시성 테스트도 같은 방식이어야 하기 때문이다.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReservationServiceTest {

    private static final LocalDateTime DEPARTURE = LocalDateTime.of(2027, 1, 10, 9, 0);

    @Autowired
    ReservationService reservationService;

    @Autowired
    FlightRepository flightRepository;

    @Autowired
    ReservationRepository reservationRepository;

    Flight flight;

    @BeforeEach
    void setUp() {
        // 정원 10 → 판매 한도 11
        flight = flightRepository.save(
                new Flight("KE1201", "GMP", "CJU", DEPARTURE, DEPARTURE.plusHours(1), 10));
    }

    @AfterEach
    void tearDown() {
        // 외래 키 때문에 예약 → 항공편 순서로 지운다.
        reservationRepository.deleteAllInBatch();
        flightRepository.deleteAllInBatch();
    }

    private int reservedCount() {
        return flightRepository.findById(flight.getId()).orElseThrow().getReservedCount();
    }

    @Test
    @DisplayName("예약하면 CONFIRMED 예약이 생기고 항공편 예약 수가 1 늘어난다")
    void reserve() {
        ReservationResponse response =
                reservationService.reserve("key-1", new ReservationCreateRequest(1L, flight.getId()));

        assertThat(response.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(reservationRepository.count()).isEqualTo(1);
        assertThat(reservedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 멱등성 키로 다시 요청하면 새로 만들지 않고 같은 예약을 돌려준다")
    void reserveWithSameIdempotencyKey() {
        ReservationCreateRequest request = new ReservationCreateRequest(1L, flight.getId());

        ReservationResponse first = reservationService.reserve("key-1", request);
        ReservationResponse retry = reservationService.reserve("key-1", request);

        assertThat(retry.id()).isEqualTo(first.id());
        assertThat(reservationRepository.count()).isEqualTo(1);
        assertThat(reservedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 항공편을 다른 키로 또 예약하면 DUPLICATE_RESERVATION")
    void reserveDuplicate() {
        reservationService.reserve("key-1", new ReservationCreateRequest(1L, flight.getId()));

        assertThatThrownBy(() ->
                reservationService.reserve("key-2", new ReservationCreateRequest(1L, flight.getId())))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DUPLICATE_RESERVATION);
        assertThat(reservedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("없는 항공편이면 FLIGHT_NOT_FOUND")
    void reserveFlightNotFound() {
        assertThatThrownBy(() ->
                reservationService.reserve("key-1", new ReservationCreateRequest(1L, 999_999L)))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FLIGHT_NOT_FOUND);
    }

    @Test
    @DisplayName("판매 한도(11)까지 팔고 나면 SOLD_OUT, 예약 행도 더 생기지 않는다")
    void reserveUntilSoldOut() {
        for (long userId = 1; userId <= 11; userId++) {
            reservationService.reserve("key-" + userId, new ReservationCreateRequest(userId, flight.getId()));
        }

        assertThatThrownBy(() ->
                reservationService.reserve("key-12", new ReservationCreateRequest(12L, flight.getId())))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.SOLD_OUT);
        assertThat(reservedCount()).isEqualTo(11);
        assertThat(reservationRepository.count()).isEqualTo(11);
    }

    @Test
    @DisplayName("취소하면 CANCELLED 가 되고 항공편 예약 수가 1 줄어든다")
    void cancel() {
        ReservationResponse reserved =
                reservationService.reserve("key-1", new ReservationCreateRequest(1L, flight.getId()));

        ReservationResponse cancelled = reservationService.cancel(reserved.id(), 1L);

        assertThat(cancelled.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(cancelled.cancelledAt()).isNotNull();
        assertThat(reservedCount()).isZero();
    }

    @Test
    @DisplayName("다른 사용자의 예약을 취소하면 RESERVATION_NOT_FOUND, 예약 수는 그대로")
    void cancelOthersReservation() {
        ReservationResponse reserved =
                reservationService.reserve("key-1", new ReservationCreateRequest(1L, flight.getId()));

        assertThatThrownBy(() -> reservationService.cancel(reserved.id(), 2L))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.RESERVATION_NOT_FOUND);
        assertThat(reservedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("이미 취소한 예약을 또 취소하면 CANNOT_CANCEL_RESERVATION, 예약 수는 더 줄지 않는다")
    void cancelTwice() {
        ReservationResponse reserved =
                reservationService.reserve("key-1", new ReservationCreateRequest(1L, flight.getId()));
        reservationService.cancel(reserved.id(), 1L);

        assertThatThrownBy(() -> reservationService.cancel(reserved.id(), 1L))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.CANNOT_CANCEL_RESERVATION);
        assertThat(reservedCount()).isZero();
    }

    @Test
    @DisplayName("취소한 항공편은 다시 예약할 수 있다")
    void reserveAgainAfterCancel() {
        ReservationResponse first =
                reservationService.reserve("key-1", new ReservationCreateRequest(1L, flight.getId()));
        reservationService.cancel(first.id(), 1L);

        ReservationResponse second =
                reservationService.reserve("key-2", new ReservationCreateRequest(1L, flight.getId()));

        assertThat(second.id()).isNotEqualTo(first.id());
        assertThat(reservedCount()).isEqualTo(1);
    }
}
