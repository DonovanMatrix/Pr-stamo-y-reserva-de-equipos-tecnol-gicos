package edu.universidad.prestamos.domain;

import java.time.Instant;
import java.util.Objects;

/** Intervalo semiabierto [inicio, fin); dos periodos contiguos no se traslapan. */
public record ReservationPeriod(Instant start, Instant end) {
    public ReservationPeriod {
        Objects.requireNonNull(start, "start is required");
        Objects.requireNonNull(end, "end is required");
        if (!start.isBefore(end)) throw new IllegalArgumentException("El inicio debe ser anterior al fin.");
    }

    public boolean overlaps(ReservationPeriod other) {
        Objects.requireNonNull(other, "other period is required");
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public boolean contains(Instant instant) {
        Objects.requireNonNull(instant, "instant is required");
        return !instant.isBefore(start) && instant.isBefore(end);
    }
}
