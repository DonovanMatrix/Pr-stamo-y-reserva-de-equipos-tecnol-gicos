package edu.universidad.prestamos.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ReservationRulesTest {

    private static final UUID UNIT = UUID.randomUUID();
    private static final UUID USER = UUID.randomUUID();

    private static final Instant START =
            Instant.parse("2026-01-01T10:00:00Z");

    private static final ReservationPeriod PERIOD =
            new ReservationPeriod(START, START.plusSeconds(3600));

    private static final EquipmentUnit ACTIVE =
            new EquipmentUnit(
                    UNIT, "Laptop A", "Laptop", "", true, UnitStatus.ACTIVE
            );

    @Test
    void periodsAreHalfOpenAndRejectInvalidBounds() {
        assertTrue(PERIOD.overlaps(
                new ReservationPeriod(
                        START.plusSeconds(3599),
                        START.plusSeconds(7200)
                )
        ));

        assertFalse(PERIOD.overlaps(
                new ReservationPeriod(
                        START.plusSeconds(3600),
                        START.plusSeconds(7200)
                )
        ));

        assertThrows(IllegalArgumentException.class,
                () -> new ReservationPeriod(START, START));
    }
    @Test
void periodContainsStartButExcludesEnd() {
    assertTrue(PERIOD.contains(START));
    assertTrue(PERIOD.contains(START.plusSeconds(30)));
    assertFalse(PERIOD.contains(PERIOD.end()));
}

    @Test
    void availabilityRequiresAnActiveUnitAndNoApprovedOverlap() {
        Reservation approved =
                reservation(ReservationStatus.APPROVED, PERIOD, null, null);

        assertFalse(ReservationRules.isAvailable(
                ACTIVE, PERIOD, List.of(approved)
        ));

        assertTrue(ReservationRules.isAvailable(
                ACTIVE,
                new ReservationPeriod(
                        PERIOD.end(), PERIOD.end().plusSeconds(60)
                ),
                List.of(approved)
        ));

        EquipmentUnit inactive = new EquipmentUnit(
                UNIT, "Laptop A", "Laptop", "", false, UnitStatus.ACTIVE
        );

        assertFalse(ReservationRules.isAvailable(
                inactive, PERIOD, List.of()
        ));

        assertTrue(ReservationRules.isAvailable(
                ACTIVE,
                PERIOD,
                List.of(reservation(
                        ReservationStatus.PENDING, PERIOD, null, null
                ))
        ));
    }

    @Test
    void outOfServiceUnitIsNotAvailable() {
        EquipmentUnit outOfService = new EquipmentUnit(
                UNIT, "Laptop A", "Laptop", "", true,
                UnitStatus.OUT_OF_SERVICE
        );

        assertFalse(ReservationRules.isAvailable(
                outOfService, PERIOD, List.of()
        ));
    }

    @Test
    void transitionsFollowTheRequiredStateMachine() {
        assertTrue(ReservationRules.canTransition(
                ReservationStatus.PENDING, ReservationStatus.APPROVED
        ));

        assertTrue(ReservationRules.canTransition(
                ReservationStatus.APPROVED, ReservationStatus.DELIVERED
        ));

        assertTrue(ReservationRules.canTransition(
                ReservationStatus.DELIVERED, ReservationStatus.RETURNED
        ));

        assertFalse(ReservationRules.canTransition(
                ReservationStatus.REJECTED, ReservationStatus.APPROVED
        ));

        assertFalse(ReservationRules.canTransition(
                ReservationStatus.RETURNED, ReservationStatus.CANCELLED
        ));
    }

    @Test
    void overdueRuleIsDeterministicAndReturnedLoansDoNotBlock() {
        Instant due = PERIOD.end();

        Reservation loan =
                reservation(ReservationStatus.DELIVERED, PERIOD, START, null);

        assertFalse(ReservationRules.requesterHasOverdueLoan(
                USER, List.of(loan), due.minusNanos(1)
        ));

        assertTrue(ReservationRules.requesterHasOverdueLoan(
                USER, List.of(loan), due
        ));

        Reservation returned =
                reservation(ReservationStatus.RETURNED, PERIOD, START, due);

        assertFalse(ReservationRules.requesterHasOverdueLoan(
                USER, List.of(returned), due.plusSeconds(1)
        ));
    }

    @Test
    void deliveryMustBeWithinPeriodAndReturnCannotPrecedeDelivery() {
        Reservation approved =
                reservation(ReservationStatus.APPROVED, PERIOD, null, null);

        assertThrows(IllegalStateException.class,
                () -> ReservationRules.deliver(
                        approved, ACTIVE, PERIOD.start().minusSeconds(1)
                ));

        Reservation delivered =
                ReservationRules.deliver(approved, ACTIVE, PERIOD.start());

        assertEquals(ReservationStatus.DELIVERED, delivered.status());

        assertThrows(IllegalArgumentException.class,
                () -> ReservationRules.returnUnit(
                        delivered, PERIOD.start().minusNanos(1)
                ));

        assertEquals(
                ReservationStatus.RETURNED,
                ReservationRules.returnUnit(
                        delivered, PERIOD.start()
                ).status()
        );
    }

    private static Reservation reservation(
            ReservationStatus status,
            ReservationPeriod period,
            Instant delivered,
            Instant returned
    ) {
        return new Reservation(
                UUID.randomUUID(), UNIT, USER, period, "", status,
                null, null, null, delivered, returned
        );
    }
    @Test
void overdueLoanOfAnotherUserDoesNotBlockRequester() {
    Reservation loan = reservation(
            ReservationStatus.DELIVERED, PERIOD, START, null
    );

    UUID anotherUser = UUID.randomUUID();

    assertFalse(ReservationRules.requesterHasOverdueLoan(
            anotherUser, List.of(loan), PERIOD.end()
    ));
}
}