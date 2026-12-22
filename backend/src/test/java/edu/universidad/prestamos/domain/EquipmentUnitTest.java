package edu.universidad.prestamos.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EquipmentUnitTest {

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () ->
            new EquipmentUnit(UUID.randomUUID(), " ", "Laptop",
                    "", true, UnitStatus.ACTIVE));
    }

    @Test
    void rejectsBlankType() {
        assertThrows(IllegalArgumentException.class, () ->
            new EquipmentUnit(UUID.randomUUID(), "Laptop A", " ",
                    "", true, UnitStatus.ACTIVE));
    }
}
