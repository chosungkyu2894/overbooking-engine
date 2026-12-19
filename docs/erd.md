# ERD

```mermaid
erDiagram
    users ||--o{ reservations : ""
    routes ||--o{ flights : ""
    flights ||--o{ reservations : ""
    reservations ||--o| reaccommodations : ""

    users {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR name
        VARCHAR role
    }

    routes {
        BIGINT id PK
        CHAR origin
        CHAR destination
        DECIMAL no_show_rate
        DATETIME no_show_calculated_at
    }

    flights {
        BIGINT id PK
        BIGINT route_id FK
        VARCHAR flight_number
        DATETIME departure_at
        INT capacity
        INT booking_limit
        INT reserved_count
        VARCHAR status
        BIGINT version
    }

    reservations {
        BIGINT id PK
        BIGINT user_id FK
        BIGINT flight_id FK
        VARCHAR status
        VARCHAR idempotency_key
        DATETIME checked_in_at
    }

    reaccommodations {
        BIGINT id PK
        BIGINT original_reservation_id FK
        BIGINT new_reservation_id FK
        VARCHAR status
        INT compensation_amount
    }

    overbooking_policy {
        BIGINT id PK
        DECIMAL default_no_show_rate
        DECIMAL max_overbooking_ratio
    }

    processed_events {
        VARCHAR consumer PK
        VARCHAR event_id PK
    }
```

- `flights.booking_limit`: 노쇼율로 계산한 판매 한도. 정원의 110%를 넘지 않는다.
- `flights.reserved_count`: 현재 유효 예약 수. 예약할 때 이 값으로 한도를 검사한다.
- `reservations.idempotency_key`: 같은 요청이 다시 와도 예약이 중복 생성되지 않게 한다. (`user_id`, `idempotency_key`) UNIQUE.
- `processed_events`: Kafka 메시지 중복 처리 방지용.
