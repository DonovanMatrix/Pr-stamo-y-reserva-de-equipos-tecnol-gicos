package edu.universidad.prestamos.adapters.in.web;

import edu.universidad.prestamos.application.EquipmentCatalog;
import edu.universidad.prestamos.domain.EquipmentUnit;
import edu.universidad.prestamos.domain.UnitStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
import java.time.Instant;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {
    private final EquipmentCatalog catalog;
    public EquipmentController(EquipmentCatalog catalog) { this.catalog = catalog; }

    @GetMapping public List<EquipmentResponse> list() {
        return catalog.list().stream().map(EquipmentResponse::from).toList();
    }

    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(@PathVariable UUID id, @RequestParam Instant start, @RequestParam Instant end) {
        return new AvailabilityResponse(id, start, end, catalog.isAvailable(id,
                new edu.universidad.prestamos.domain.ReservationPeriod(start, end)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentResponse create(@Valid @RequestBody EquipmentRequest request) {
        return EquipmentResponse.from(catalog.create(request.name(), request.type(), request.description()));
    }

    @PutMapping("/{id}")
    public EquipmentResponse update(@PathVariable UUID id, @Valid @RequestBody EquipmentUpdate request) {
        return EquipmentResponse.from(catalog.update(id, request.name(), request.type(), request.description(),
                request.operationalStatus()));
    }

    @DeleteMapping("/{id}")
    public EquipmentResponse deactivate(@PathVariable UUID id) {
        return EquipmentResponse.from(catalog.deactivate(id));
    }

    public record EquipmentRequest(@NotBlank @Size(max=160) String name,
                                   @NotBlank @Size(max=100) String type,
                                   @Size(max=2000) String description) {}
    public record EquipmentUpdate(@NotBlank @Size(max=160) String name,
                                  @NotBlank @Size(max=100) String type,
                                  @Size(max=2000) String description,
                                  @NotNull UnitStatus operationalStatus) {}
    public record EquipmentResponse(UUID id, String name, String type, String description,
                                    boolean active, UnitStatus operationalStatus) {
        static EquipmentResponse from(EquipmentUnit unit) {
            return new EquipmentResponse(unit.id(), unit.name(), unit.type(), unit.description(),
                    unit.active(), unit.operationalStatus());
        }
    }
    public record AvailabilityResponse(UUID unitId, Instant start, Instant end, boolean available) {}
}
