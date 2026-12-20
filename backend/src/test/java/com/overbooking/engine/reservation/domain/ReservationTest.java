package com.overbooking.engine.reservation.domain;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.Flight;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationTest {

    private static final LocalDateTime DEPARTURE = LocalDateTime.of(2027, 1, 10, 9, 0);

    private final Flight flight = new Flight("KE1201", "ICN", "CJU", DEPARTURE, DEPARTURE.plusMinutes(70), 180);

    @Test
    @DisplayName("예약을 만들면 CONFIRMED 상태로 시작한다")
    void create() {
        Reservation reservation = new Reservation(1L, flight, "key-1");

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(reservation.getCancelledAt()).isNull();
    }

    @Test
    @DisplayName("CONFIRMED 예약을 취소하면 CANCELLED가 되고 취소 시각이 기록된다")
    void cancel() {
        Reservation reservation = new Reservation(1L, flight, "key-1");

        reservation.cancel();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(reservation.getCancelledAt()).isNotNull();
    }

    @Test
    @DisplayName("이미 취소한 예약을 다시 취소하면 CANNOT_CANCEL_RESERVATION 예외가 난다")
    void cancelTwice() {
        Reservation reservation = new Reservation(1L, flight, "key-1");
        reservation.cancel();

        assertThatThrownBy(reservation::cancel)
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.CANNOT_CANCEL_RESERVATION);
    }

    @Test
    @DisplayName("예약한 사용자인지 확인할 수 있다")
    void isOwnedBy() {
        Reservation reservation = new Reservation(1L, flight, "key-1");

        assertThat(reservation.isOwnedBy(1L)).isTrue();
        assertThat(reservation.isOwnedBy(2L)).isFalse();
    }
}
