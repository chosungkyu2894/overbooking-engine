package com.overbooking.engine.common.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    FLIGHT_NOT_FOUND(HttpStatus.NOT_FOUND, "항공편을 찾을 수 없습니다."),
    DUPLICATE_FLIGHT(HttpStatus.CONFLICT, "같은 편명과 출발 시각의 항공편이 이미 있습니다."),

    RESERVATION_NOT_FOUND(HttpStatus.NOT_FOUND, "예약을 찾을 수 없습니다."),
    RESERVATION_CLOSED(HttpStatus.CONFLICT, "예약을 받지 않는 항공편입니다."),
    SOLD_OUT(HttpStatus.CONFLICT, "판매 한도가 모두 찼습니다."),
    DUPLICATE_RESERVATION(HttpStatus.CONFLICT, "이미 예약한 항공편입니다."),
    CANNOT_CANCEL_RESERVATION(HttpStatus.CONFLICT, "취소할 수 없는 상태의 예약입니다.");

    private final HttpStatus status;
    private final String message;
}