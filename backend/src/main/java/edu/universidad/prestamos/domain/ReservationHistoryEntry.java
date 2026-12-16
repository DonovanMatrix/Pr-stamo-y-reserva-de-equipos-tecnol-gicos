package edu.universidad.prestamos.domain;

import java.time.Instant;
import java.util.UUID;

public record ReservationHistoryEntry(UUID reservationId, String event, Instant occurredAt, UUID actorId) {}
