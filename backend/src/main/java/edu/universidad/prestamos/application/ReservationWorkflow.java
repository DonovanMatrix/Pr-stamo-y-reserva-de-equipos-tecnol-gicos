package edu.universidad.prestamos.application;

import edu.universidad.prestamos.domain.Reservation;
import edu.universidad.prestamos.domain.ReservationRules;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import edu.universidad.prestamos.ports.ReservationRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class ReservationWorkflow {
    private final EquipmentUnitRepository units;
    private final ReservationRepository reservations;
    public ReservationWorkflow(EquipmentUnitRepository units, ReservationRepository reservations) {
        this.units = Objects.requireNonNull(units); this.reservations = Objects.requireNonNull(reservations);
    }
    public Reservation reject(UUID id, UUID actorId, Instant at) {
        return save(id, actorId, ReservationRules.reject(requireReservation(id), at));
    }
    public Reservation cancelOwn(UUID id, UUID requesterId, Instant at) {
        Reservation request = requireReservation(id);
        if (!request.requesterId().equals(requesterId)) throw new SecurityException("La solicitud no pertenece a este usuario.");
        return save(id, requesterId, ReservationRules.cancel(request, at));
    }
    public Reservation deliver(UUID id, UUID actorId, Instant at) {
        Reservation request = requireReservation(id);
        var unit = units.findById(request.unitId()).orElseThrow(() -> new IllegalArgumentException("No existe la unidad."));
        return save(id, actorId, ReservationRules.deliver(request, unit, at));
    }
    public Reservation returnUnit(UUID id, UUID actorId, Instant at) {
        return save(id, actorId, ReservationRules.returnUnit(requireReservation(id), at));
    }
    private Reservation requireReservation(UUID id) {
        return reservations.findById(id).orElseThrow(() -> new IllegalArgumentException("No existe la solicitud."));
    }
    private Reservation save(UUID id, UUID actorId, Reservation updated) {
        return reservations.save(updated, actorId);
    }
}
