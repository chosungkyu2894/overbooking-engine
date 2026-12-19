package com.overbooking.engine.common.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    FLIGHT_NOT_FOUND(HttpStatus.NOT_FOUND, "항공편을 찾을 수 없습니다."),
    DUPLICATE_FLIGHT(HttpStatus.CONFLICT, "같은 편명과 출발 시각의 항공편이 이미 있습니다.");

    private final HttpStatus status;
    private final String message;
}