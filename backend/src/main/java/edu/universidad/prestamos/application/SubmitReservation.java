package edu.universidad.prestamos.application;

import edu.universidad.prestamos.domain.*;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import edu.universidad.prestamos.ports.ReservationRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class SubmitReservation {
    private final EquipmentUnitRepository units;
    private final ReservationRepository reservations;
    public SubmitReservation(EquipmentUnitRepository units, ReservationRepository reservations) {
        this.units = Objects.requireNonNull(units); this.reservations = Objects.requireNonNull(reservations);
    }
    public Reservation execute(UUID requesterId, UUID unitId, ReservationPeriod period, String reason, Instant evaluatedAt) {
        Objects.requireNonNull(requesterId); Objects.requireNonNull(evaluatedAt);
        var unit = units.findById(unitId).orElseThrow(() -> new IllegalArgumentException("No existe la unidad solicitada."));
        if (!ReservationRules.isAvailable(unit, period, reservations.findByUnitId(unitId)))
            throw new IllegalStateException("La unidad no está disponible para ese periodo.");
        if (ReservationRules.requesterHasOverdueLoan(requesterId, reservations.findByRequesterId(requesterId), evaluatedAt))
            throw new IllegalStateException("El solicitante tiene un préstamo vencido sin devolver.");
        return reservations.save(new Reservation(UUID.randomUUID(), unitId, requesterId, period, reason,
                ReservationStatus.PENDING, null, null, null, null, null), requesterId);
    }
}
