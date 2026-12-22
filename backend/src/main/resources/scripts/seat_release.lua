-- 좌석 1개를 반납한다. 카운터가 없으면 아무것도 하지 않는다.
-- KEYS[1] : flight:{id}:remaining
-- 반환값 :  1 = 반납함, 0 = 카운터가 없어 건너뜀

if redis.call('EXISTS', KEYS[1]) == 0 then
    return 0
end

redis.call('INCR', KEYS[1])
return 1