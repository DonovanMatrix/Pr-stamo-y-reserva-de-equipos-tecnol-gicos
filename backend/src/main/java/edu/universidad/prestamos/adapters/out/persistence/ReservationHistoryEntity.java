package edu.universidad.prestamos.adapters.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservation_history")
public class ReservationHistoryEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "reservation_id", nullable = false)
    private UUID reservationId;
    @Column(nullable = false, length = 32)
    private String event;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(nullable = false, columnDefinition = "text")
    private String details = "";

    protected ReservationHistoryEntity() {}

    public ReservationHistoryEntity(UUID reservationId, String event, Instant occurredAt, UUID actorId) {
        this.reservationId = reservationId;
        this.event = event;
        this.occurredAt = occurredAt;
        this.actorId = actorId;
    }

    public edu.universidad.prestamos.domain.ReservationHistoryEntry toDomain() {
        return new edu.universidad.prestamos.domain.ReservationHistoryEntry(reservationId, event, occurredAt, actorId);
    }
}
