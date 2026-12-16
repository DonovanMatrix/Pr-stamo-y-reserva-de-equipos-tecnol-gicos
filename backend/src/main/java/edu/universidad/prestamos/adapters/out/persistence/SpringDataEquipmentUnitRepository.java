package edu.universidad.prestamos.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface SpringDataEquipmentUnitRepository extends JpaRepository<EquipmentUnitEntity, UUID> {}
