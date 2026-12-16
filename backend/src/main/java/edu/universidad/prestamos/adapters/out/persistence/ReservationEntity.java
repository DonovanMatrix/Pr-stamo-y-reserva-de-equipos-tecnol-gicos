package edu.universidad.prestamos.adapters.out.persistence;

import edu.universidad.prestamos.domain.Reservation;
import edu.universidad.prestamos.domain.ReservationPeriod;
import edu.universidad.prestamos.domain.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservation")
public class ReservationEntity {
    @Id
    private UUID id;
    @Column(name = "unit_id", nullable = false)
    private UUID unitId;
    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;
    @Column(name = "period_start", nullable = false)
    private Instant periodStart;
    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;
    @Column(nullable = false, columnDefinition = "text")
    private String reason;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReservationStatus status;
    @Column(name = "approved_at")
    private Instant approvedAt;
    @Column(name = "rejected_at")
    private Instant rejectedAt;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;
    @Column(name = "delivered_at")
    private Instant deliveredAt;
    @Column(name = "returned_at")
    private Instant returnedAt;
    @Version
    @Column(nullable = false)
    private Long version;

    protected ReservationEntity() {}

    public static ReservationEntity from(Reservation reservation) {
        ReservationEntity entity = new ReservationEntity();
        entity.id = reservation.id();
        entity.unitId = reservation.unitId();
        entity.requesterId = reservation.requesterId();
        entity.periodStart = reservation.period().start();
        entity.periodEnd = reservation.period().end();
        entity.reason = reservation.reason();
        entity.status = reservation.status();
        entity.approvedAt = reservation.approvedAt();
        entity.rejectedAt = reservation.rejectedAt();
        entity.cancelledAt = reservation.cancelledAt();
        entity.deliveredAt = reservation.deliveredAt();
        entity.returnedAt = reservation.returnedAt();
        return entity;
    }

    public void carryVersion(Long currentVersion) { this.version = currentVersion; }
    public Long getVersion() { return version; }

    public Reservation toDomain() {
        return new Reservation(id, unitId, requesterId, new ReservationPeriod(periodStart, periodEnd),
                reason, status, approvedAt, rejectedAt, cancelledAt, deliveredAt, returnedAt);
    }
}
