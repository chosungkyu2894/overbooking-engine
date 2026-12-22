package com.overbooking.engine.reservation.infra;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 항공편별 남은 좌석 수를 Redis에 두고, 예약 요청이 DB에 가기 전에 걸러낸다.
 * 키: flight:{flightId}:remaining
 */
@Component
@RequiredArgsConstructor
public class SeatCounter {

    public static final long ACQUIRED = 1L;          // 좌석 확보 성공
    public static final long SOLD_OUT = 0L;          // 매진
    public static final long NOT_INITIALIZED = -1L;  // 카운터 없음 → initIfAbsent 후 다시 시도

    private final StringRedisTemplate redisTemplate;
    private final RedisScript<Long> seatAcquireScript;   // 필드 이름 = 빈 이름 (RedisScriptConfig 의 메서드 이름)
    private final RedisScript<Long> seatReleaseScript;

    /**
     * 좌석 1개를 확보한다. (seat_acquire.lua)
     * 반환: ACQUIRED / SOLD_OUT / NOT_INITIALIZED
     */
    public long tryAcquire(Long flightId) {
        return redisTemplate.execute(seatAcquireScript, List.of(key(flightId)));
    }

    /**
     * 카운터가 없을 때만 남은 좌석 수로 만든다. (SET key value NX)
     * 이미 있으면 아무것도 하지 않는다.
     */
    public void initIfAbsent(Long flightId, int remaining) {
        redisTemplate.opsForValue().setIfAbsent(key(flightId), String.valueOf(remaining));
    }

    /**
     * 좌석 1개를 반납한다. 카운터가 없으면 아무것도 하지 않는다. (seat_release.lua)
     */
    public void release(Long flightId) {
        redisTemplate.execute(seatReleaseScript, List.of(key(flightId)));
    }

    private String key(Long flightId) {
        return "flight:" + flightId + ":remaining";
    }
}
