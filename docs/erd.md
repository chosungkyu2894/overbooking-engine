# ERD

```mermaid
erDiagram
    flights ||--o{ reservations : ""

    flights {
        BIGINT id PK
        VARCHAR flight_number
        VARCHAR origin
        VARCHAR destination
        DATETIME departure_at
        DATETIME arrival_at
        INT capacity
        INT booking_limit
        INT reserved_count
        VARCHAR status
    }

    reservations {
        BIGINT id PK
        BIGINT user_id
        BIGINT flight_id FK
        VARCHAR status
        VARCHAR idempotency_key
        DATETIME created_at
        DATETIME cancelled_at
    }
```

- `flights`: 같은 편명은 같은 출발 시각에 하나만 등록할 수 있다. (`flight_number`, `departure_at`) UNIQUE.
- `flights.booking_limit`: 판매 한도. 정원의 110%.
- `flights.reserved_count`: 현재 유효 예약 수. 예약할 때 이 값으로 한도를 검사한다.
- `reservations.idempotency_key`: 같은 요청이 다시 와도 예약이 중복 생성되지 않게 한다. (`user_id`, `idempotency_key`) UNIQUE.
