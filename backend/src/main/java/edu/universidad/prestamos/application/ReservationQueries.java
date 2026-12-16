package edu.universidad.prestamos.application;

import edu.universidad.prestamos.domain.Reservation;
import edu.universidad.prestamos.domain.ReservationPeriod;
import edu.universidad.prestamos.domain.ReservationStatus;
import edu.universidad.prestamos.ports.ReservationRepository;
import edu.universidad.prestamos.ports.ReservationHistoryRepository;
import edu.universidad.prestamos.domain.ReservationHistoryEntry;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ReservationQueries {
    private final ReservationRepository reservations;
    private final ReservationHistoryRepository history;
    public ReservationQueries(ReservationRepository reservations, ReservationHistoryRepository history) {
        this.reservations = Objects.requireNonNull(reservations); this.history = Objects.requireNonNull(history);
    }
    public List<Reservation> list(UUID requesterId, boolean lab, ReservationStatus status, UUID unitId,
                                  UUID filteredRequester, Instant from, Instant to) {
        List<Reservation> source = lab ? reservations.findAll() : reservations.findByRequesterId(requesterId);
        ReservationPeriod range = from != null && to != null ? new ReservationPeriod(from, to) : null;
        return source.stream()
                .filter(r -> status == null || r.status() == status)
                .filter(r -> unitId == null || r.unitId().equals(unitId))
                .filter(r -> !lab || filteredRequester == null || r.requesterId().equals(filteredRequester))
                .filter(r -> range == null || r.period().overlaps(range))
                .toList();
    }

    public Reservation get(UUID id, UUID requesterId, boolean lab) {
        Reservation request = reservations.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la solicitud."));
        if (!lab && !request.requesterId().equals(requesterId))
            throw new SecurityException("No tienes permiso para consultar esta solicitud.");
        return request;
    }

    public List<ReservationHistoryEntry> history(UUID id, UUID requesterId, boolean lab) {
        get(id, requesterId, lab);
        return history.findByReservationId(id);
    }
}
