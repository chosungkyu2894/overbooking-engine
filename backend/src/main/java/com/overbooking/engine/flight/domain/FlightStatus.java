package com.overbooking.engine.flight.domain;

public enum FlightStatus {
    SCHEDULED,        // 판매 중
    CHECK_IN_OPEN,    // 체크인 진행 중
    CHECK_IN_CLOSED,  // 체크인 마감 (초과 인원 판정)
    DEPARTED,         // 출발
    CANCELLED         // 운항 취소
}
