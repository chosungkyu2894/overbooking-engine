package com.overbooking.engine.reservation.service;

import com.overbooking.engine.reservation.dto.ReservationResponse;

/**
 * created: true = 새로 예약함, false = 같은 멱등성 키로 이미 만든 예약을 돌려줌
 */
public record ReserveResult(ReservationResponse reservation, boolean created) {
}