package edu.universidad.prestamos.adapters.in.web;

import edu.universidad.prestamos.application.EquipmentCatalog;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import edu.universidad.prestamos.ports.ReservationRepository;
import edu.universidad.prestamos.ports.ReservationHistoryRepository;
import edu.universidad.prestamos.application.ReservationWorkflow;
import edu.universidad.prestamos.application.ReservationQueries;
import edu.universidad.prestamos.application.SubmitReservation;
import edu.universidad.prestamos.application.ApproveReservation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;

@Configuration
public class ApplicationConfiguration {
    @Bean EquipmentCatalog equipmentCatalog(EquipmentUnitRepository units, ReservationRepository reservations) {
        return new EquipmentCatalog(units, reservations);
    }
    @Bean Clock systemClock() { return Clock.systemUTC(); }
    @Bean ReservationWorkflow reservationWorkflow(EquipmentUnitRepository units, ReservationRepository reservations) {
        return new ReservationWorkflow(units, reservations);
    }
    @Bean ReservationQueries reservationQueries(ReservationRepository reservations, ReservationHistoryRepository history) {
        return new ReservationQueries(reservations, history);
    }
    @Bean SubmitReservation submitReservation(EquipmentUnitRepository units, ReservationRepository reservations) {
        return new SubmitReservation(units, reservations);
    }
    @Bean ApproveReservation approveReservation(EquipmentUnitRepository units, ReservationRepository reservations) {
        return new ApproveReservation(units, reservations);
    }
}
