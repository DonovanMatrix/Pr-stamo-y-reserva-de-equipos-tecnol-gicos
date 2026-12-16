package edu.universidad.prestamos.adapters.out.persistence;

import edu.universidad.prestamos.domain.UnitStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "equipment_unit")
public class EquipmentUnitEntity {
    @Id
    private UUID id;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(nullable = false, length = 100)
    private String type;
    @Column(nullable = false, columnDefinition = "text")
    private String description;
    @Column(nullable = false)
    private boolean active;
    @Enumerated(EnumType.STRING)
    @Column(name = "operational_status", nullable = false, length = 32)
    private UnitStatus operationalStatus;

    protected EquipmentUnitEntity() {}

    public static EquipmentUnitEntity fromDomain(edu.universidad.prestamos.domain.EquipmentUnit unit) {
        return new EquipmentUnitEntity(unit.id(), unit.name(), unit.type(), unit.description(),
                unit.active(), unit.operationalStatus());
    }

    public EquipmentUnitEntity(UUID id, String name, String type, String description,
                               boolean active, UnitStatus operationalStatus) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.description = description;
        this.active = active;
        this.operationalStatus = operationalStatus;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }
    public UnitStatus getOperationalStatus() { return operationalStatus; }
}
