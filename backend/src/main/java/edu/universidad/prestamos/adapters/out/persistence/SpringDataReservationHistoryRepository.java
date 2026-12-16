package edu.universidad.prestamos.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SpringDataReservationHistoryRepository extends JpaRepository<ReservationHistoryEntity, Long> {
    List<ReservationHistoryEntity> findAllByReservationIdOrderByOccurredAtAsc(UUID reservationId);
    long countByReservationId(UUID reservationId);
}


