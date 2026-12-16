package edu.universidad.prestamos.ports;

import edu.universidad.prestamos.domain.EquipmentUnit;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface EquipmentUnitRepository {
    Optional<EquipmentUnit> findById(UUID id);
    List<EquipmentUnit> findAll();
    EquipmentUnit save(EquipmentUnit unit);
}
