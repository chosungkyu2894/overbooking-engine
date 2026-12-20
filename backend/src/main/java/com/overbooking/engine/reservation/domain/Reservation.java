package com.overbooking.engine.reservation.domain;

import com.overbooking.engine.common.error.BusinessException;
import com.overbooking.engine.common.error.ErrorCode;
import com.overbooking.engine.flight.domain.Flight;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "reservations",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_reservations_user_id_idempotency_key",
                columnNames = {"user_id", "idempotency_key"}
        ),
        indexes = {
                @Index(name = "idx_reservations_flight_id_status", columnList = "flight_id, status"),
                @Index(name = "idx_reservations_user_id_created_at", columnList = "user_id, created_at")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 로그인(4단계) 전까지는 요청에서 받은 사용자 ID를 그대로 저장한다.
    @Column(nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private ReservationStatus status;

    @Column(nullable = false, length = 64)
    private String idempotencyKey;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime cancelledAt;

    public Reservation(Long userId, Flight flight, String idempotencyKey) {
        this.userId = userId;
        this.flight = flight;
        this.idempotencyKey = idempotencyKey;
        this.status = ReservationStatus.CONFIRMED;
    }

    /**
     * 예약을 취소한다.
     * 규칙
     * - CONFIRMED 상태일 때만 취소할 수 있다. 아니면 BusinessException(CANNOT_CANCEL_RESERVATION)
     * - 취소하면 상태는 CANCELLED, cancelledAt은 현재 시각
     */
    public void cancel() {
        if (status != ReservationStatus.CONFIRMED) {
            throw new BusinessException(ErrorCode.CANNOT_CANCEL_RESERVATION);
        }
        this.status = ReservationStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
    }

    public boolean isOwnedBy(Long userId) {
        return this.userId.equals(userId);
    }
}
