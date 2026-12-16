package edu.universidad.prestamos.ports;

import edu.universidad.prestamos.domain.Reservation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository {
    Optional<Reservation> findById(UUID id);
    List<Reservation> findByUnitId(UUID unitId);
    List<Reservation> findByRequesterId(UUID requesterId);
    List<Reservation> findAll();
    Reservation save(Reservation reservation, UUID actorId);
}
