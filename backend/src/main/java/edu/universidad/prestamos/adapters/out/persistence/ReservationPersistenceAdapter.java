package edu.universidad.prestamos.adapters.out.persistence;

import edu.universidad.prestamos.domain.Reservation;
import edu.universidad.prestamos.domain.ReservationRules;
import edu.universidad.prestamos.domain.ReservationStatus;
import edu.universidad.prestamos.ports.ReservationRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional
public class ReservationPersistenceAdapter implements ReservationRepository {
    private final SpringDataReservationRepository repository;
    private final SpringDataReservationHistoryRepository history;
    private final Clock clock;
    public ReservationPersistenceAdapter(SpringDataReservationRepository repository,
            SpringDataReservationHistoryRepository history, Clock clock) {
        this.repository = repository; this.history = history; this.clock = clock;
    }
    @Override public Optional<Reservation> findById(UUID id) { return repository.findById(id).map(ReservationEntity::toDomain); }
    @Override public List<Reservation> findByUnitId(UUID unitId) {
        return repository.findAllByUnitId(unitId).stream().map(ReservationEntity::toDomain).toList();
    }
    @Override public List<Reservation> findByRequesterId(UUID requesterId) {
        return repository.findAllByRequesterId(requesterId).stream().map(ReservationEntity::toDomain).toList();
    }
    @Override public List<Reservation> findAll() { return repository.findAll().stream().map(ReservationEntity::toDomain).toList(); }
    @Override public Reservation save(Reservation reservation, UUID actorId) {
        var existing = repository.findById(reservation.id()).orElse(null);
        var previous = existing == null ? null : existing.toDomain();
        if (previous == null && reservation.status() != ReservationStatus.PENDING)
            throw new IllegalStateException("Una solicitud nueva debe iniciar pendiente.");
        if (previous != null && previous.status() != reservation.status()
                && !ReservationRules.canTransition(previous.status(), reservation.status()))
            throw new IllegalStateException("La solicitud cambió de estado y ya no admite esta transición.");
        if (previous != null && previous.status() == reservation.status())
            throw new IllegalStateException("La solicitud ya fue procesada por otra acción.");
        var entity = ReservationEntity.from(reservation);
        if (existing != null) entity.carryVersion(existing.getVersion());
        var stored = repository.save(entity).toDomain();
        if (previous == null || previous.status() != stored.status()) {
            Instant occurredAt = eventTime(stored);
            history.save(new ReservationHistoryEntity(stored.id(), stored.status().name(), occurredAt, actorId));
        }
        return stored;
    }

    private Instant eventTime(Reservation reservation) {
        return switch (reservation.status()) {
            case APPROVED -> reservation.approvedAt();
            case REJECTED -> reservation.rejectedAt();
            case CANCELLED -> reservation.cancelledAt();
            case DELIVERED -> reservation.deliveredAt();
            case RETURNED -> reservation.returnedAt();
            default -> Instant.now(clock);
        };
    }
}
