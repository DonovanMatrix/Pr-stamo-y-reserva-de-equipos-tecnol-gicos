package edu.universidad.prestamos.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Reservation(UUID id, UUID unitId, UUID requesterId, ReservationPeriod period,
                          String reason, ReservationStatus status, Instant approvedAt,
                          Instant rejectedAt, Instant cancelledAt, Instant deliveredAt,
                          Instant returnedAt) {
    public Reservation {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(unitId, "unitId is required");
        Objects.requireNonNull(requesterId, "requesterId is required");
        Objects.requireNonNull(period, "period is required");
        Objects.requireNonNull(status, "status is required");
        reason = reason == null ? "" : reason.trim();
    }

    public boolean blocksAvailability() {
        return status == ReservationStatus.APPROVED || status == ReservationStatus.DELIVERED;
    }

    public boolean isOverdueAndUnreturnedAt(Instant now) {
        Objects.requireNonNull(now, "now is required");
        return status == ReservationStatus.DELIVERED && returnedAt == null && !now.isBefore(period.end());
    }
}
