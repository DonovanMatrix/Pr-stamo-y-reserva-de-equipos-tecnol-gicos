package edu.universidad.prestamos.domain;

import java.util.Objects;
import java.util.UUID;

public record EquipmentUnit(UUID id, String name, String type, String description,
                            boolean active, UnitStatus operationalStatus) {
    public EquipmentUnit {
        Objects.requireNonNull(id, "id is required");
        name = requireText(name, "name is required");
        type = requireText(type, "type is required");
        description = description == null ? "" : description.trim();
        Objects.requireNonNull(operationalStatus, "operationalStatus is required");
    }

    public boolean isReservable() { return active && operationalStatus == UnitStatus.ACTIVE; }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }
}
