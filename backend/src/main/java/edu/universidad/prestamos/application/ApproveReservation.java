package edu.universidad.prestamos.application;

import edu.universidad.prestamos.domain.Reservation;
import edu.universidad.prestamos.domain.ReservationRules;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import edu.universidad.prestamos.ports.ReservationRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class ApproveReservation {
    private final EquipmentUnitRepository units;
    private final ReservationRepository reservations;
    public ApproveReservation(EquipmentUnitRepository units, ReservationRepository reservations) {
        this.units = Objects.requireNonNull(units); this.reservations = Objects.requireNonNull(reservations);
    }
    public Reservation execute(UUID reservationId, UUID actorId, Instant approvedAt) {
        Objects.requireNonNull(actorId); Objects.requireNonNull(approvedAt);
        Reservation request = reservations.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la solicitud."));
        var unit = units.findById(request.unitId())
                .orElseThrow(() -> new IllegalArgumentException("No existe la unidad de la solicitud."));
        var others = reservations.findByUnitId(unit.id()).stream().filter(r -> !r.id().equals(request.id())).toList();
        if (!ReservationRules.isAvailable(unit, request.period(), others))
            throw new IllegalStateException("La unidad no está disponible para ese periodo.");
        if (ReservationRules.requesterHasOverdueLoan(request.requesterId(),
                reservations.findByRequesterId(request.requesterId()), approvedAt))
            throw new IllegalStateException("El solicitante tiene un préstamo vencido sin devolver.");
        return reservations.save(ReservationRules.approve(request, approvedAt), actorId);
    }
}
