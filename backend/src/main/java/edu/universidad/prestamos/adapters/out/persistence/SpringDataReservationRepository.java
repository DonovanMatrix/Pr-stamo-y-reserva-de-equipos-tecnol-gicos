package edu.universidad.prestamos.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SpringDataReservationRepository extends JpaRepository<ReservationEntity, UUID> {
    List<ReservationEntity> findAllByUnitId(UUID unitId);
    List<ReservationEntity> findAllByRequesterId(UUID requesterId);
}
