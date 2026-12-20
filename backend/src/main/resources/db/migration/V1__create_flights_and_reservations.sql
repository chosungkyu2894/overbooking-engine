CREATE TABLE flights
(
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    flight_number  VARCHAR(10) NOT NULL,
    origin         VARCHAR(3)  NOT NULL,
    destination    VARCHAR(3)  NOT NULL,
    departure_at   DATETIME(6) NOT NULL,
    arrival_at     DATETIME(6) NOT NULL,
    capacity       INT         NOT NULL,
    booking_limit  INT         NOT NULL,
    reserved_count INT         NOT NULL,
    status         VARCHAR(20) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_flights_flight_number_departure_at UNIQUE (flight_number, departure_at),
    INDEX idx_flights_origin_destination_departure_at (origin, destination, departure_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE reservations
(
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    user_id         BIGINT      NOT NULL,
    flight_id       BIGINT      NOT NULL,
    status          VARCHAR(30) NOT NULL,
    idempotency_key VARCHAR(64) NOT NULL,
    created_at      DATETIME(6) NOT NULL,
    cancelled_at    DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_reservations_user_id_idempotency_key UNIQUE (user_id, idempotency_key),
    CONSTRAINT fk_reservations_flight_id FOREIGN KEY (flight_id) REFERENCES flights (id),
    INDEX idx_reservations_flight_id_status (flight_id, status),
    INDEX idx_reservations_user_id_created_at (user_id, created_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
