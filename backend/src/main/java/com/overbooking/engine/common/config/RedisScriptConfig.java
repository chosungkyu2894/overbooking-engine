package com.overbooking.engine.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisScriptConfig {

    // 반환값: 1 = 차감 성공, 0 = 매진, -1 = 카운터 없음
    @Bean
    public RedisScript<Long> seatAcquireScript() {
        return RedisScript.of(new ClassPathResource("scripts/seat_acquire.lua"), Long.class);
    }

    // 반환값 :  1 = 반납함, 0 = 카운터가 없어 건너뜀
    @Bean
    public RedisScript<Long> seatReleaseScript() {
        return RedisScript.of(new ClassPathResource("scripts/seat_release.lua"), Long.class);
    }
}
