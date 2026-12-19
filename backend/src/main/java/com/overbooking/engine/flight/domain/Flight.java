package com.overbooking.engine.flight.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "flights",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_flights_flight_number_departure_at",
                columnNames = {"flight_number", "departure_at"}
        ),
        indexes = @Index(
                name = "idx_flights_origin_destination_departure_at",
                columnList = "origin, destination, departure_at"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Flight {

    private static final int MAX_OVERBOOKING_PERCENT = 110;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String flightNumber;

    @Column(nullable = false, length = 3)
    private String origin;

    @Column(nullable = false, length = 3)
    private String destination;

    @Column(nullable = false)
    private LocalDateTime departureAt;

    @Column(nullable = false)
    private LocalDateTime arrivalAt;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int bookingLimit;

    @Column(nullable = false)
    private int reservedCount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private FlightStatus status;

    public Flight(String flightNumber, String origin, String destination,
                  LocalDateTime departureAt, LocalDateTime arrivalAt, int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("정원은 1 이상이어야 합니다.");
        }
        if (!arrivalAt.isAfter(departureAt)) {
            throw new IllegalArgumentException("도착 시각은 출발 시각보다 늦어야 합니다.");
        }
        this.flightNumber = flightNumber;
        this.origin = origin;
        this.destination = destination;
        this.departureAt = departureAt;
        this.arrivalAt = arrivalAt;
        this.capacity = capacity;
        this.bookingLimit = capacity * MAX_OVERBOOKING_PERCENT / 100;
        this.reservedCount = 0;
        this.status = FlightStatus.SCHEDULED;
    }
}