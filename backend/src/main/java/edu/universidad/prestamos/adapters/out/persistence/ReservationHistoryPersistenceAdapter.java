package edu.universidad.prestamos.adapters.out.persistence;

import edu.universidad.prestamos.domain.ReservationHistoryEntry;
import edu.universidad.prestamos.ports.ReservationHistoryRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public class ReservationHistoryPersistenceAdapter implements ReservationHistoryRepository {
    private final SpringDataReservationHistoryRepository repository;
    public ReservationHistoryPersistenceAdapter(SpringDataReservationHistoryRepository repository) { this.repository = repository; }
    @Override public List<ReservationHistoryEntry> findByReservationId(UUID reservationId) {
        return repository.findAllByReservationIdOrderByOccurredAtAsc(reservationId).stream()
                .map(ReservationHistoryEntity::toDomain).toList();
    }
}
