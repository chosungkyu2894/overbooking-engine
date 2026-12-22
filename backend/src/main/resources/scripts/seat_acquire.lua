-- 남은 좌석을 확인하고, 있으면 1 차감한다.
-- KEYS[1] : flight:{id}:remaining
-- 반환값 :  1 = 차감 성공, 0 = 매진, -1 = 카운터 없음(초기화 필요)

local remaining = redis.call('GET', KEYS[1])

if remaining == false then
    return -1
end

if tonumber(remaining) <= 0 then
    return 0
end

redis.call('DECR', KEYS[1])
return 1