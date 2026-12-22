package com.overbooking.engine.reservation.service;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.repository.FlightRepository;
import com.overbooking.engine.reservation.domain.Reservation;
import com.overbooking.engine.reservation.dto.ReservationCreateRequest;
import com.overbooking.engine.reservation.dto.ReservationResponse;
import com.overbooking.engine.reservation.infra.SeatCounter;
import com.overbooking.engine.reservation.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 예약 요청 흐름을 조율한다. 트랜잭션은 걸지 않는다.
 * 1. 멱등성 확인  2. Redis 게이트  3. DB 트랜잭션(ReservationService)  4. 실패하면 Redis에 좌석 반납
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationFacade {

    private final ReservationService reservationService;
    private final ReservationRepository reservationRepository;
    private final FlightRepository flightRepository;
    private final SeatCounter seatCounter;

    public ReservationResponse reserve(String idempotencyKey, ReservationCreateRequest request) {
        Long userId = request.userId();
        Long flightId = request.flightId();

        // 1. 이미 처리한 요청이면 Redis를 건드리지 않고 그대로 돌려준다.
        Optional<Reservation> existing = reservationRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return ReservationResponse.from(existing.get());
        }

        // 2. Redis 게이트: 매진이면 여기서 SOLD_OUT 예외가 나가고 DB 락은 잡지 않는다.
        boolean acquired = acquireSeat(flightId);

        // 3. DB 트랜잭션. 실패하면 Redis에서 가져간 좌석을 돌려준다.
        try {
            ReserveResult result = reservationService.reserve(idempotencyKey, request);
            if (acquired && !result.created()) {
                releaseSeat(flightId);   // 기존 예약을 돌려받았으므로 좌석을 쓰지 않았다.
            }
            return result.reservation();
        } catch (RuntimeException e) {
            if (acquired) {
                releaseSeat(flightId);
            }
            throw e;
        }
    }

    public ReservationResponse cancel(Long reservationId, Long userId) {
        // 취소가 커밋된 뒤에 좌석을 돌려준다.
        ReservationResponse response = reservationService.cancel(reservationId, userId);
        releaseSeat(response.flightId());
        return response;
    }

    /**
     * Redis에서 좌석 1개를 확보한다.
     *
     * @return true = Redis에서 확보함, false = Redis를 거치지 않음(Redis 장애 또는 항공편 없음)
     * @throws BusinessException 매진이면 SOLD_OUT
     */
    private boolean acquireSeat(Long flightId) {
        try {
            long result = seatCounter.tryAcquire(flightId);
            if (result == SeatCounter.NOT_INITIALIZED) {
                initCounter(flightId);
                result = seatCounter.tryAcquire(flightId);
            }
            if (result == SeatCounter.SOLD_OUT) {
                throw new BusinessException(ErrorCode.SOLD_OUT);
            }
            return result == SeatCounter.ACQUIRED;
        } catch (DataAccessException e) {
            log.warn("Redis 좌석 카운터를 쓸 수 없어 DB 락으로만 처리합니다. flightId={}", flightId, e);
            return false;
        }
    }

    // DB 기준 남은 좌석으로 카운터를 만든다. 항공편이 없으면 만들지 않는다(서비스가 FLIGHT_NOT_FOUND 처리).
    private void initCounter(Long flightId) {
        Optional<Flight> flight = flightRepository.findById(flightId);
        if (flight.isEmpty()) {
            return;
        }
        int remaining = flight.get().getBookingLimit() - flight.get().getReservedCount();
        seatCounter.initIfAbsent(flightId, remaining);
    }


    // 반납이 실패해도 예약·취소 결과는 그대로 둔다. 카운터가 실제보다 적어질 뿐 초과 판매는 생기지 않는다.
    private void releaseSeat(Long flightId) {
        try {
            seatCounter.release(flightId);
        } catch (DataAccessException e) {
            log.warn("Redis 좌석 반납 실패. flightId={}", flightId, e);
        }
    }
}
