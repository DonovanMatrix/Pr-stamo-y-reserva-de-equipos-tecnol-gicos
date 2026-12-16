package edu.universidad.prestamos.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

/** Reglas puras: reciben los datos variables y el tiempo desde el shell. */
public final class ReservationRules {
    private ReservationRules() {}

    public static boolean canTransition(ReservationStatus from, ReservationStatus to) {
        return switch (from) {
            case PENDING -> to == ReservationStatus.APPROVED || to == ReservationStatus.REJECTED || to == ReservationStatus.CANCELLED;
            case APPROVED -> to == ReservationStatus.CANCELLED || to == ReservationStatus.DELIVERED;
            case DELIVERED -> to == ReservationStatus.RETURNED;
            case REJECTED, CANCELLED, RETURNED -> false;
        };
    }

    public static boolean isAvailable(EquipmentUnit unit, ReservationPeriod period,
                                      Collection<Reservation> reservations) {
        Objects.requireNonNull(unit); Objects.requireNonNull(period); Objects.requireNonNull(reservations);
        return unit.isReservable() && reservations.stream().filter(Reservation::blocksAvailability)
                .filter(r -> r.unitId().equals(unit.id())).noneMatch(r -> r.period().overlaps(period));
    }

    public static boolean requesterHasOverdueLoan(UUID requesterId,
                                                   Collection<Reservation> reservations, Instant now) {
        Objects.requireNonNull(requesterId); Objects.requireNonNull(reservations); Objects.requireNonNull(now);
        return reservations.stream().filter(r -> r.requesterId().equals(requesterId))
                .anyMatch(r -> r.isOverdueAndUnreturnedAt(now));
    }

    public static Reservation approve(Reservation r, Instant at) {
        requireTransition(r, ReservationStatus.APPROVED, "Solo se aprueban solicitudes pendientes.");
        return copy(r, ReservationStatus.APPROVED, at, null, null, null, null);
    }

    public static Reservation reject(Reservation r, Instant at) {
        requireTransition(r, ReservationStatus.REJECTED, "Solo se rechazan solicitudes pendientes.");
        return copy(r, ReservationStatus.REJECTED, null, at, null, null, null);
    }

    public static Reservation cancel(Reservation r, Instant at) {
        requireTransition(r, ReservationStatus.CANCELLED, "Solo se cancelan solicitudes pendientes o aprobadas.");
        return copy(r, ReservationStatus.CANCELLED, null, null, at, null, null);
    }

    public static Reservation deliver(Reservation r, EquipmentUnit unit, Instant at) {
        requireTransition(r, ReservationStatus.DELIVERED, "Solo se entrega una solicitud aprobada.");
        if (!r.unitId().equals(unit.id())) throw new IllegalArgumentException("La unidad no corresponde a la solicitud.");
        if (!unit.isReservable()) throw new IllegalStateException("La unidad está inactiva o fuera de servicio.");
        if (at.isBefore(r.period().start()) || !at.isBefore(r.period().end()))
            throw new IllegalStateException("La entrega debe ocurrir durante el periodo aprobado.");
        return copy(r, ReservationStatus.DELIVERED, null, null, null, at, null);
    }

    public static Reservation returnUnit(Reservation r, Instant at) {
        requireTransition(r, ReservationStatus.RETURNED, "Solo se devuelve un préstamo entregado.");
        if (at.isBefore(r.deliveredAt())) throw new IllegalArgumentException("La devolución no puede ser anterior a la entrega.");
        return copy(r, ReservationStatus.RETURNED, null, null, null, null, at);
    }

    public static void requireTransition(Reservation r, ReservationStatus target, String message) {
        Objects.requireNonNull(r);
        if (!canTransition(r.status(), target)) throw new IllegalStateException(message);
    }

    private static Reservation copy(Reservation r, ReservationStatus status, Instant approved,
                                    Instant rejected, Instant cancelled, Instant delivered, Instant returned) {
        return new Reservation(r.id(), r.unitId(), r.requesterId(), r.period(), r.reason(), status,
                approved != null ? approved : r.approvedAt(), rejected != null ? rejected : r.rejectedAt(),
                cancelled != null ? cancelled : r.cancelledAt(), delivered != null ? delivered : r.deliveredAt(),
                returned != null ? returned : r.returnedAt());
    }
}
