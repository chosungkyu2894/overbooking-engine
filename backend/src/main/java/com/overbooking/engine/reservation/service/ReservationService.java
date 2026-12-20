package com.overbooking.engine.reservation.service;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.Flight;
import com.overbooking.engine.flight.repository.FlightRepository;
import com.overbooking.engine.reservation.domain.Reservation;
import com.overbooking.engine.reservation.domain.ReservationStatus;
import com.overbooking.engine.reservation.dto.ReservationCreateRequest;
import com.overbooking.engine.reservation.dto.ReservationResponse;
import com.overbooking.engine.reservation.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {

    // 1인 1편 1예약: 이 상태의 예약이 있으면 같은 항공편을 또 예약할 수 없다.
    private static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN);

    private final ReservationRepository reservationRepository;
    private final FlightRepository flightRepository;

    /**
     * 예약한다.
     * 순서
     * 1. 같은 (userId, idempotencyKey)로 이미 만든 예약이 있으면 새로 만들지 말고 그 예약을 그대로 돌려준다.
     * 2. 항공편을 찾는다. 없으면 FLIGHT_NOT_FOUND
     * 3. 이 사용자가 이 항공편에 유효한 예약(ACTIVE_STATUSES)이 있으면 DUPLICATE_RESERVATION
     * 4. flight.reserve() 로 한도 검사 + 예약 수 증가
     * 5. Reservation 을 만들어 저장하고 ReservationResponse 로 돌려준다.
     */
    @Transactional
    public ReservationResponse reserve(String idempotencyKey, ReservationCreateRequest request) {
        Long userId = request.userId();
        Long flightId = request.flightId();

        // 1. 같은 요청이 다시 온 경우: 새로 만들지 않고 처음 결과를 돌려준다.
        Optional<Reservation> existing =
                reservationRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return ReservationResponse.from(existing.get());
        }

        // 2. 항공편 조회
        Flight flight = flightRepository.findByIdForUpdate(flightId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FLIGHT_NOT_FOUND));

        // 3. 1인 1편 1예약
        if (reservationRepository.existsByUserIdAndFlightIdAndStatusIn(userId, flightId, ACTIVE_STATUSES)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESERVATION);
        }

        // 4. 한도 검사 + 예약 수 증가 (변경 감지로 커밋 시 UPDATE)
        flight.reserve();

        // 5. 저장
        Reservation reservation = reservationRepository.save(new Reservation(userId, flight, idempotencyKey));
        return ReservationResponse.from(reservation);
    }

    /**
     * 예약을 취소한다.
     * 순서
     * 1. 예약을 찾는다. 없거나 다른 사용자의 예약이면 RESERVATION_NOT_FOUND
     * 2. reservation.cancel()
     * 3. 항공편 예약 수를 하나 줄인다: reservation.getFlight().cancelReservation()
     * 4. ReservationResponse 로 돌려준다.
     */
    @Transactional
    public ReservationResponse cancel(Long reservationId, Long userId) {
        // 1. 없거나 남의 예약이면 똑같이 404 (남의 예약이 있는지조차 알려주지 않는다)
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESERVATION_NOT_FOUND));
        if (!reservation.isOwnedBy(userId)) {
            throw new BusinessException(ErrorCode.RESERVATION_NOT_FOUND);
        }

        // 2~3. 예약 취소 + 항공편 예약 수 감소 (둘 다 변경 감지로 반영)
        reservation.cancel();
        reservation.getFlight().cancelReservation();

        return ReservationResponse.from(reservation);
    }

    public List<ReservationResponse> findByUser(Long userId) {
        return reservationRepository.findAllWithFlightByUserId(userId).stream()
                .map(ReservationResponse::from)
                .toList();
    }
}
