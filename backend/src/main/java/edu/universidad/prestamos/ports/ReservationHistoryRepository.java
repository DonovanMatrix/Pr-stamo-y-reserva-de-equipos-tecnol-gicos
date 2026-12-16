package edu.universidad.prestamos.ports;

import edu.universidad.prestamos.domain.ReservationHistoryEntry;
import java.util.List;
import java.util.UUID;

public interface ReservationHistoryRepository { List<ReservationHistoryEntry> findByReservationId(UUID reservationId); }
