package edu.universidad.prestamos;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import edu.universidad.prestamos.adapters.out.persistence.SpringDataEquipmentUnitRepository;
import edu.universidad.prestamos.adapters.out.persistence.SpringDataReservationHistoryRepository;
import edu.universidad.prestamos.adapters.out.persistence.SpringDataReservationRepository;
import edu.universidad.prestamos.domain.*;
import edu.universidad.prestamos.ports.EquipmentUnitRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ApplicationIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18"))
            .withDatabaseName("prestamo_test")
            .withUsername("test_user")
            .withPassword("test_password");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("demo.users.solicitante-password", () -> "integration-requester-password");
        registry.add("demo.users.laboratorista-password", () -> "integration-lab-password");
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SpringDataEquipmentUnitRepository equipment;
    @Autowired EquipmentUnitRepository unitPort;
    @Autowired SpringDataReservationRepository reservations;
    @Autowired SpringDataReservationHistoryRepository histories;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired UserDetailsService users;

    @BeforeEach void cleanDatabase() {
        jdbc.update("DELETE FROM reservation_history");
        jdbc.update("DELETE FROM reservation");
        jdbc.update("DELETE FROM equipment_unit");
    }

    @Test void healthChecksTheRealTestDatabaseAndAnonymousReservationAccessIs401() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"));
        mvc.perform(get("/api/reservations")).andExpect(status().isUnauthorized());
    }

    @Test void realLoginUsesBCryptSessionCsrfAndRoleAuthorization() throws Exception {
        String encoded = users.loadUserByUsername("solicitante.demo").getPassword();
        assertTrue(encoded.startsWith("$2a$") || encoded.startsWith("$2b$"));
        assertTrue(passwordEncoder.matches("integration-requester-password", encoded));
        assertNotEquals("integration-requester-password", encoded);

        Auth requester = login("solicitante.demo", "integration-requester-password");
        mvc.perform(get("/api/me").session(requester.session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.authenticated").value(true));
        mvc.perform(post("/api/equipment").session(requester.session).contentType(MediaType.APPLICATION_JSON)
                        .header("X-CSRF-TOKEN", csrf(requester.session).token)
                        .content("{\"name\":\"No permitido\",\"type\":\"Laptop\"}"))
                .andExpect(status().isForbidden());

        Auth lab = login("laboratorista.demo", "integration-lab-password");
        String csrf = csrf(lab.session).token;
        mvc.perform(post("/api/equipment").session(lab.session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Equipo sin token\",\"type\":\"Laptop\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/equipment").session(lab.session).header("X-CSRF-TOKEN", "invalid-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Equipo token malo\",\"type\":\"Laptop\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/equipment").session(lab.session).header("X-CSRF-TOKEN", csrf)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Equipo protegido\",\"type\":\"Laptop\"}"))
                .andExpect(status().isCreated());

        String logoutToken = csrf(lab.session).token;
        mvc.perform(post("/logout").session(lab.session).header("X-CSRF-TOKEN", logoutToken))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/me")).andExpect(status().isOk()).andExpect(jsonPath("$.authenticated").value(false));
        String refreshed = csrf(null).token;
        assertNotNull(refreshed);
        assertNotEquals(logoutToken, refreshed);
    }

    @Test void clientCannotChooseOwnerAndForeignRequesterCannotReadOrCancel() throws Exception {
        EquipmentUnit unit = new EquipmentUnit(UUID.randomUUID(), "Laptop de prueba", "Laptop", "", true, UnitStatus.ACTIVE);
        unitPort.save(unit);
        Auth requester = login("solicitante.demo", "integration-requester-password");
        Instant start = Instant.now().plusSeconds(60);
        Instant end = start.plusSeconds(3600);
        UUID spoofedOwner = UUID.randomUUID();
        MvcResult created = mvc.perform(post("/api/reservations").session(requester.session)
                        .header("X-CSRF-TOKEN", csrf(requester.session).token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitId\":\"" + unit.id() + "\",\"start\":\"" + start + "\",\"end\":\"" + end
                                + "\",\"requesterId\":\"" + spoofedOwner + "\"}"))
                .andExpect(status().isCreated()).andReturn();
        UUID reservationId = UUID.fromString(JsonPath.read(created.getResponse().getContentAsString(), "$.id"));
        UUID actualOwner = UUID.nameUUIDFromBytes("synthetic-user:solicitante.demo".getBytes(StandardCharsets.UTF_8));
        assertEquals(actualOwner.toString(), JsonPath.read(created.getResponse().getContentAsString(), "$.requesterId"));
        assertNotEquals(spoofedOwner, actualOwner);

        UUID foreignOwner = UUID.randomUUID();
        UUID foreignId = UUID.randomUUID();
        reservations.save(ReservationEntityFactory.pending(foreignId, unit.id(), foreignOwner,
                new ReservationPeriod(start, end)));
        mvc.perform(get("/api/reservations/{id}", foreignId).session(requester.session))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/reservations/{id}/cancel", foreignId).session(requester.session)
                        .header("X-CSRF-TOKEN", csrf(requester.session).token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations/{id}", reservationId).session(requester.session))
                .andExpect(status().isOk());
    }

    @Test void smokeFlowPersistsReservationAndEveryLifecycleEventInPostgres() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.database").value("UP"));
        Auth lab = login("laboratorista.demo", "integration-lab-password");
        MvcResult unitResult = mvc.perform(post("/api/equipment").session(lab.session)
                        .header("X-CSRF-TOKEN", csrf(lab.session).token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Proyector smoke\",\"type\":\"Proyector\",\"description\":\"Sintético\"}"))
                .andExpect(status().isCreated()).andReturn();
        UUID unitId = UUID.fromString(JsonPath.read(unitResult.getResponse().getContentAsString(), "$.id"));
        Auth requester = login("solicitante.demo", "integration-requester-password");
        Instant now = Instant.now();
        MvcResult requestResult = mvc.perform(post("/api/reservations").session(requester.session)
                        .header("X-CSRF-TOKEN", csrf(requester.session).token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unitId\":\"" + unitId + "\",\"start\":\"" + now.minusSeconds(10)
                                + "\",\"end\":\"" + now.plusSeconds(3600) + "\",\"reason\":\"Smoke test\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andReturn();
        UUID id = UUID.fromString(JsonPath.read(requestResult.getResponse().getContentAsString(), "$.id"));
        mvc.perform(post("/api/reservations/{id}/approve", id).session(lab.session)
                        .header("X-CSRF-TOKEN", csrf(lab.session).token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(post("/api/reservations/{id}/deliver", id).session(lab.session)
                        .header("X-CSRF-TOKEN", csrf(lab.session).token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DELIVERED"));
        mvc.perform(post("/api/reservations/{id}/return", id).session(lab.session)
                        .header("X-CSRF-TOKEN", csrf(lab.session).token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RETURNED"));
        assertEquals(ReservationStatus.RETURNED, reservations.findById(id).orElseThrow().toDomain().status());
        assertEquals(4, histories.countByReservationId(id));
    }

    private Auth login(String username, String password) throws Exception {
        Csrf initial = csrf(null);
        MvcResult result = mvc.perform(post("/login").session(initial.session)
                        .header("X-CSRF-TOKEN", initial.token)
                        .param("username", username).param("password", password))
                .andExpect(status().isNoContent()).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session, "La autenticación debe crear una sesión server-side.");
        assertNotEquals(initial.token, csrf(session).token, "El token CSRF debe renovarse tras el login.");
        return new Auth(session, initial.token);
    }

    private Csrf csrf(MockHttpSession session) throws Exception {
        var request = get("/api/csrf");
        if (session != null) request.session(session);
        MvcResult result = mvc.perform(request).andExpect(status().isOk()).andReturn();
        MockHttpSession active = (MockHttpSession) result.getRequest().getSession(false);
        return new Csrf(active, JsonPath.read(result.getResponse().getContentAsString(), "$.token"));
    }

    private record Auth(MockHttpSession session, String tokenBeforeLogin) {}
    private record Csrf(MockHttpSession session, String token) {}

    private static final class ReservationEntityFactory {
        static edu.universidad.prestamos.adapters.out.persistence.ReservationEntity pending(
                UUID id, UUID unit, UUID owner, ReservationPeriod period) {
            return edu.universidad.prestamos.adapters.out.persistence.ReservationEntity.from(
                    new Reservation(id, unit, owner, period, "foreign fixture", ReservationStatus.PENDING,
                            null, null, null, null, null));
        }
    }
}






