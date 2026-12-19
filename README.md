# overbooking-engine

항공편 좌석 예약 시스템입니다.

- 동시에 예약 요청이 몰려도 판매 한도를 넘지 않도록 제어합니다.
- 노선별 노쇼율을 바탕으로 정원보다 조금 더 판매합니다(오버부킹).
- 체크인 마감 후 탑승 인원이 정원을 넘으면 대체 항공편으로 자동 재배정합니다.

## 기술 스택

- Backend: Java 21, Spring Boot, Spring Data JPA, Spring Security
- Frontend: React, TypeScript, Vite
- Infra: MySQL 8.4, Redis 7, Kafka 3.8, Docker Compose

## 구조

```
backend/    Spring Boot API 서버
frontend/   React 앱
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

헬스 체크: http://localhost:8080/actuator/health
