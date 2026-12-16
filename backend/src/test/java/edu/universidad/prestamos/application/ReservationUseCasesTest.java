package edu.universidad.prestamos.application;

import static org.junit.jupiter.api.Assertions.*;
import edu.universidad.prestamos.domain.*;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import edu.universidad.prestamos.ports.ReservationRepository;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReservationUseCasesTest {
    private final UUID unitId = UUID.randomUUID();
    private final UUID requester = UUID.randomUUID();
    private final UUID lab = UUID.randomUUID();
    private final Instant now = Instant.parse("2026-04-10T12:00:00Z");
    private Memory memory;
    private Units units;
    private SubmitReservation submit;
    private ApproveReservation approve;
    private ReservationWorkflow workflow;

    @BeforeEach void setUp() {
        memory = new Memory();
        units = new Units();
        units.save(new EquipmentUnit(unitId, "Laptop 01", "Laptop", "Sintética", true, UnitStatus.ACTIVE));
        submit = new SubmitReservation(units, memory);
        approve = new ApproveReservation(units, memory);
        workflow = new ReservationWorkflow(units, memory);
    }

    @Test void submitsApprovesDeliversAndReturnsUsingOnlyMemoryPorts() {
        Reservation pending = submit.execute(requester, unitId, period(now.plusSeconds(60), now.plusSeconds(7200)), "Práctica", now);
        assertEquals(ReservationStatus.PENDING, pending.status());
        assertEquals(ReservationStatus.APPROVED, approve.execute(pending.id(), lab, now).status());
        assertEquals(ReservationStatus.DELIVERED, workflow.deliver(pending.id(), lab, now.plusSeconds(60)).status());
        assertEquals(ReservationStatus.RETURNED, workflow.returnUnit(pending.id(), lab, now.plusSeconds(120)).status());
    }

    @Test void rejectsOverlappingApprovalAndAllowsTouchingPeriods() {
        Reservation first = submit.execute(requester, unitId, period(now, now.plusSeconds(3600)), "A", now);
        Reservation second = submit.execute(UUID.randomUUID(), unitId, period(now.plusSeconds(1800), now.plusSeconds(5400)), "B", now);
        approve.execute(first.id(), lab, now);
        assertThrows(IllegalStateException.class, () -> approve.execute(second.id(), lab, now));
        Reservation adjacent = submit.execute(UUID.randomUUID(), unitId,
                period(now.plusSeconds(3600), now.plusSeconds(7200)), "C", now);
        assertEquals(ReservationStatus.APPROVED, approve.execute(adjacent.id(), lab, now).status());
    }

    @Test void requesterCannotCancelSomeoneElsesReservationAndInvalidTransitionDoesNotSave() {
        Reservation pending = submit.execute(requester, unitId, period(now, now.plusSeconds(60)), "", now);
        assertThrows(SecurityException.class, () -> workflow.cancelOwn(pending.id(), UUID.randomUUID(), now));
        assertEquals(ReservationStatus.PENDING, memory.findById(pending.id()).orElseThrow().status());
        workflow.reject(pending.id(), lab, now);
        assertThrows(IllegalStateException.class, () -> workflow.cancelOwn(pending.id(), requester, now));
        assertEquals(ReservationStatus.REJECTED, memory.findById(pending.id()).orElseThrow().status());
    }

    @Test void blocksNewRequestWhileRequesterHasOverdueUnreturnedLoan() {
        Reservation original = submit.execute(requester, unitId, period(now.minusSeconds(7200), now.minusSeconds(3600)), "", now.minusSeconds(7200));
        approve.execute(original.id(), lab, now.minusSeconds(7200));
        workflow.deliver(original.id(), lab, now.minusSeconds(7200));
        assertThrows(IllegalStateException.class, () -> submit.execute(requester, unitId,
                period(now.plusSeconds(60), now.plusSeconds(120)), "", now));
        workflow.returnUnit(original.id(), lab, now);
        assertDoesNotThrow(() -> submit.execute(requester, unitId,
                period(now.plusSeconds(60), now.plusSeconds(120)), "", now));
    }

    private static ReservationPeriod period(Instant from, Instant to) { return new ReservationPeriod(from, to); }

    private static final class Units implements EquipmentUnitRepository {
        private final Map<UUID, EquipmentUnit> units = new HashMap<>();
        @Override public Optional<EquipmentUnit> findById(UUID id) { return Optional.ofNullable(units.get(id)); }
        @Override public List<EquipmentUnit> findAll() { return List.copyOf(units.values()); }
        @Override public EquipmentUnit save(EquipmentUnit unit) { units.put(unit.id(), unit); return unit; }
    }

    private static final class Memory implements ReservationRepository {
        private final Map<UUID, Reservation> reservations = new LinkedHashMap<>();
        @Override public Optional<Reservation> findById(UUID id) { return Optional.ofNullable(reservations.get(id)); }
        @Override public List<Reservation> findByUnitId(UUID id) { return reservations.values().stream().filter(r -> r.unitId().equals(id)).toList(); }
        @Override public List<Reservation> findByRequesterId(UUID id) { return reservations.values().stream().filter(r -> r.requesterId().equals(id)).toList(); }
        @Override public List<Reservation> findAll() { return List.copyOf(reservations.values()); }
        @Override public Reservation save(Reservation reservation, UUID actor) { reservations.put(reservation.id(), reservation); return reservation; }
    }
}
