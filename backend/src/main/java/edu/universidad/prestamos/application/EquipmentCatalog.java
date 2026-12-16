package edu.universidad.prestamos.application;

import edu.universidad.prestamos.domain.EquipmentUnit;
import edu.universidad.prestamos.domain.UnitStatus;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import edu.universidad.prestamos.ports.ReservationRepository;
import edu.universidad.prestamos.domain.ReservationPeriod;
import edu.universidad.prestamos.domain.ReservationRules;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class EquipmentCatalog {
    private final EquipmentUnitRepository units;
    private final ReservationRepository reservations;
    public EquipmentCatalog(EquipmentUnitRepository units, ReservationRepository reservations) {
        this.units = Objects.requireNonNull(units); this.reservations = Objects.requireNonNull(reservations);
    }

    public List<EquipmentUnit> list() { return units.findAll(); }

    public boolean isAvailable(UUID id, ReservationPeriod period) {
        var unit = units.findById(id).orElseThrow(() -> new IllegalArgumentException("No existe la unidad."));
        return ReservationRules.isAvailable(unit, period, reservations.findByUnitId(id));
    }

    public EquipmentUnit create(String name, String type, String description) {
        return units.save(new EquipmentUnit(UUID.randomUUID(), name, type, description, true, UnitStatus.ACTIVE));
    }

    public EquipmentUnit update(UUID id, String name, String type, String description, UnitStatus status) {
        var current = units.findById(id).orElseThrow(() -> new IllegalArgumentException("No existe la unidad."));
        return units.save(new EquipmentUnit(current.id(), name, type, description,
                current.active(), Objects.requireNonNull(status)));
    }

    public EquipmentUnit deactivate(UUID id) {
        var current = units.findById(id).orElseThrow(() -> new IllegalArgumentException("No existe la unidad."));
        return units.save(new EquipmentUnit(current.id(), current.name(), current.type(), current.description(),
                false, current.operationalStatus()));
    }
}
