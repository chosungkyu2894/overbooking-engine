package com.overbooking.engine.reservation.domain;

public enum ReservationStatus {
    CONFIRMED,              // 예약 확정
    CANCELLED,              // 취소
    CHECKED_IN,             // 체크인 완료
    NO_SHOW,                // 체크인 마감까지 체크인 안 함
    REACCOMMODATED,         // 초과 인원으로 다른 항공편에 재배정됨
    REACCOMMODATION_FAILED  // 대체 항공편이 없어 재배정 실패
}
