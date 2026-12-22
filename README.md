# overbooking-engine

항공편 좌석 예약 시스템입니다. 동시에 예약 요청이 몰려도 판매 한도를 넘지 않도록 하는 데 중점을 두었습니다.

## 주요 기능

- 항공편 등록, 조회, 검색
- 좌석 예약, 취소, 내 예약 조회
- 정원의 110%까지 판매하고, 한도를 넘는 예약은 거절
- 같은 요청이 다시 와도 예약은 한 번만 생성 (멱등성 키)

## 동시성 제어

- Redis 카운터로 매진된 요청을 먼저 거절하고, 최종 확인은 DB 비관적 락으로 합니다.
- Redis가 응답하지 않으면 DB 락만으로 예약을 처리합니다.

개발하면서 해결한 문제

| 문제 | 해결 |
|---|---|
| 동시 예약 시 데드락과 예약 수 불일치 | 항공편을 처음 읽을 때 배타 락 획득 |
| 같은 사용자의 동시 요청이 중복 예약됨 | 스냅샷이 만들어지기 전에 락을 먼저 획득 |
| 예약과 취소가 겹치면 예약 수가 틀어짐 | 취소에도 같은 항공편 락 적용 |

## 기술 스택

- Java 21, Spring Boot 4, Spring Data JPA
- MySQL 8.4, Redis 7.4, Flyway
- JUnit 5, Testcontainers, GitHub Actions

## 예정

- 노선별 노쇼율을 반영한 판매 한도 계산
- 정원 초과 시 대체 항공편으로 자동 재배정 (Kafka)
- 예약 화면 (React)

## 구조

```
backend/    Spring Boot API 서버
infra/      로컬 개발용 docker-compose
docs/       ERD 등 설계 문서
```

## 로컬 실행

필요: JDK 21, Docker

```bash
# MySQL(3307), Redis(6379), Kafka(9092) 실행
docker compose -f infra/docker-compose.yml up -d

# 백엔드 실행 (http://localhost:8080)
cd backend
./gradlew bootRun
```

- 헬스 체크: http://localhost:8080/actuator/health
- API 문서: http://localhost:8080/swagger-ui.html
