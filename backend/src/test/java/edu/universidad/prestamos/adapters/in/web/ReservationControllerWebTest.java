package edu.universidad.prestamos.adapters.in.web;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import edu.universidad.prestamos.application.*;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@WebMvcTest(ReservationController.class)
@Import({ApiExceptionHandler.class, ReservationControllerWebTest.TestSecurity.class})
class ReservationControllerWebTest {
    @Autowired MockMvc mvc;
    @MockitoBean SubmitReservation submit;
    @MockitoBean ApproveReservation approve;
    @MockitoBean ReservationWorkflow workflow;
    @MockitoBean ReservationQueries queries;
    @MockitoBean Clock clock;

    @Test void anonymousGets401AndRequesterCanListOwnReservations() throws Exception {
        mvc.perform(get("/api/reservations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reservations").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("solicitante.demo").roles("SOLICITANTE")))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void wrongProfileGets403BeforeApplicationIsCalled() throws Exception {
        mvc.perform(post("/api/reservations/{id}/approve", UUID.randomUUID()).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("solicitante.demo").roles("SOLICITANTE")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownershipFailureFromApplicationBecomes403() throws Exception {
        UUID id = UUID.randomUUID();
        when(queries.get(eq(id), any(UUID.class), eq(false)))
                .thenThrow(new SecurityException("La solicitud pertenece a otra cuenta."));
        mvc.perform(get("/api/reservations/{id}", id).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("solicitante.demo").roles("SOLICITANTE"))).andExpect(status().isForbidden());
    }

    @Test
    void permittedLabCanListAllReservations() throws Exception {
        mvc.perform(get("/api/reservations").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("laboratorista.demo").roles("LABORATORISTA"))).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @TestConfiguration(proxyBeanMethods=false)
    @EnableWebSecurity
    static class TestSecurity {
        @Bean SecurityFilterChain testChain(HttpSecurity http) throws Exception {
            return http.csrf(csrf -> {})
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers(HttpMethod.POST, "/api/reservations/*/approve", "/api/reservations/*/reject", "/api/reservations/*/deliver", "/api/reservations/*/return").hasRole("LABORATORISTA")
                            .requestMatchers(HttpMethod.GET, "/api/reservations/**").hasAnyRole("SOLICITANTE", "LABORATORISTA")
                            .anyRequest().authenticated())
                    .exceptionHandling(errors -> errors.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                    .build();
        }
    }
}


