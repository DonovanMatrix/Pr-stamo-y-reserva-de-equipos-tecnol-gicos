package edu.universidad.prestamos.adapters.out.persistence;

import edu.universidad.prestamos.domain.EquipmentUnit;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

@Repository
public class EquipmentUnitPersistenceAdapter implements EquipmentUnitRepository {
    private final SpringDataEquipmentUnitRepository repository;
    public EquipmentUnitPersistenceAdapter(SpringDataEquipmentUnitRepository repository) { this.repository = repository; }
    @Override public Optional<EquipmentUnit> findById(UUID id) {
        return repository.findById(id).map(this::toDomain);
    }
    @Override public List<EquipmentUnit> findAll() { return repository.findAll().stream().map(this::toDomain).toList(); }
    @Override public EquipmentUnit save(EquipmentUnit unit) { return toDomain(repository.save(EquipmentUnitEntity.fromDomain(unit))); }
    private EquipmentUnit toDomain(EquipmentUnitEntity entity) {
        return new EquipmentUnit(entity.getId(), entity.getName(), entity.getType(), entity.getDescription(),
                entity.isActive(), entity.getOperationalStatus());
    }
}
