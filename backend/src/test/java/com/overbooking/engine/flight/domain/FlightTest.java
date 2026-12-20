package com.overbooking.engine.flight.domain;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlightTest {

    private static final LocalDateTime DEPARTURE = LocalDateTime.of(2027, 1, 10, 9, 0);
    private static final LocalDateTime ARRIVAL = DEPARTURE.plusHours(1);

    @Test
    @DisplayName("항공편을 만들면 판매 중 상태, 예약 0건으로 시작한다")
    void create() {
        Flight flight = new Flight("KE1201", "ICN", "CJU", DEPARTURE, ARRIVAL, 180);

        assertThat(flight.getFlightNumber()).isEqualTo("KE1201");
        assertThat(flight.getCapacity()).isEqualTo(180);
        assertThat(flight.getReservedCount()).isZero();
        assertThat(flight.getStatus()).isEqualTo(FlightStatus.SCHEDULED);
    }

    @ParameterizedTest(name = "정원 {0} → 판매 한도 {1}")
    @CsvSource({
            "180, 198",
            "15, 16",
            "1, 1"
    })
    @DisplayName("판매 한도는 정원의 110%를 내림한 값이다")
    void bookingLimit(int capacity, int expectedLimit) {
        Flight flight = new Flight("KE1201", "ICN", "CJU", DEPARTURE, ARRIVAL, capacity);

        assertThat(flight.getBookingLimit()).isEqualTo(expectedLimit);
    }

    @Test
    @DisplayName("정원이 0 이하면 항공편을 만들 수 없다")
    void capacityMustBePositive() {
        assertThatThrownBy(() -> new Flight("KE1201", "ICN", "CJU", DEPARTURE, ARRIVAL, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("정원");
    }

    @Test
    @DisplayName("도착 시각이 출발 시각과 같거나 빠르면 항공편을 만들 수 없다")
    void arrivalMustBeAfterDeparture() {
        assertThatThrownBy(() -> new Flight("KE1201", "ICN", "CJU", DEPARTURE, DEPARTURE, 180))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("도착");
    }

    @Test
    @DisplayName("예약을 받으면 예약 수가 1 늘어난다")
    void reserve() {
        Flight flight = new Flight("KE1201", "ICN", "CJU", DEPARTURE, ARRIVAL, 180);

        flight.reserve();

        assertThat(flight.getReservedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("판매 한도까지만 예약을 받고, 그 이상은 SOLD_OUT 예외가 난다")
    void reserveUntilLimit() {
        Flight flight = new Flight("KE1201", "ICN", "CJU", DEPARTURE, ARRIVAL, 10); // 한도 11

        for (int i = 0; i < 11; i++) {
            flight.reserve();
        }

        assertThat(flight.getReservedCount()).isEqualTo(11);
        assertThatThrownBy(flight::reserve)
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.SOLD_OUT);
        assertThat(flight.getReservedCount()).isEqualTo(11);
    }

    @Test
    @DisplayName("예약이 취소되면 예약 수가 1 줄어든다")
    void cancelReservation() {
        Flight flight = new Flight("KE1201", "ICN", "CJU", DEPARTURE, ARRIVAL, 180);
        flight.reserve();

        flight.cancelReservation();

        assertThat(flight.getReservedCount()).isZero();
    }

    @Test
    @DisplayName("예약 수가 0인데 취소하면 IllegalStateException이 난다")
    void cancelReservationWhenZero() {
        Flight flight = new Flight("KE1201", "ICN", "CJU", DEPARTURE, ARRIVAL, 180);

        assertThatThrownBy(flight::cancelReservation)
                .isInstanceOf(IllegalStateException.class);
    }
}