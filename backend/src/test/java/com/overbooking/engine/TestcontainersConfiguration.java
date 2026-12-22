package com.overbooking.engine;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mysql.MySQLContainer;

/**
 * 통합 테스트용 MySQL과 Redis를 Docker 컨테이너로 띄운다.
 * - 로컬 docker-compose DB와 분리되어 테스트 데이터가 섞이지 않는다.
 * - @ServiceConnection 이 컨테이너 주소·계정을 datasource 설정에 자동으로 넣어 준다.
 * - 같은 설정을 쓰는 테스트 클래스끼리는 스프링 컨텍스트와 함께 컨테이너도 재사용된다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    MySQLContainer mysqlContainer() {
        return new MySQLContainer("mysql:8.4");
    }


    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redisContainer() {
        return new GenericContainer<>("redis:7.4").withExposedPorts(6379);
    }
}
