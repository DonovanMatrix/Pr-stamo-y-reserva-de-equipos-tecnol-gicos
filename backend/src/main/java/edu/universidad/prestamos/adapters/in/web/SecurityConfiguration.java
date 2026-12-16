package edu.universidad.prestamos.adapters.in.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.http.SessionCreationPolicy;

@Configuration
public class SecurityConfiguration {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService demoUsers(PasswordEncoder encoder,
            @Value("${demo.users.solicitante-password:solicitante-demo-cambio-local}") String requesterPassword,
            @Value("${demo.users.laboratorista-password:laboratorista-demo-cambio-local}") String labPassword) {
        return new org.springframework.security.provisioning.InMemoryUserDetailsManager(
                User.withUsername("solicitante.demo").password(encoder.encode(requesterPassword)).roles("SOLICITANTE").build(),
                User.withUsername("laboratorista.demo").password(encoder.encode(labPassword)).roles("LABORATORISTA").build());
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationSuccessHandler loginSuccess = (request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value());
        LogoutSuccessHandler logoutSuccess = (request, response, authentication) -> response.setStatus(HttpStatus.NO_CONTENT.value());
        return http
                .csrf(csrf -> csrf.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers("/api/csrf", "/api/me", "/login", "/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/equipment/**").hasAnyRole("SOLICITANTE", "LABORATORISTA")
                        .requestMatchers(HttpMethod.POST, "/api/equipment/**").hasRole("LABORATORISTA")
                        .requestMatchers(HttpMethod.PUT, "/api/equipment/**").hasRole("LABORATORISTA")
                        .requestMatchers(HttpMethod.DELETE, "/api/equipment/**").hasRole("LABORATORISTA")
                        .requestMatchers(HttpMethod.POST, "/api/reservations").hasRole("SOLICITANTE")
                        .requestMatchers(HttpMethod.GET, "/api/reservations/**").hasAnyRole("SOLICITANTE", "LABORATORISTA")
                        .requestMatchers(HttpMethod.POST, "/api/reservations/*/approve", "/api/reservations/*/reject",
                                "/api/reservations/*/deliver", "/api/reservations/*/return").hasRole("LABORATORISTA")
                        .requestMatchers(HttpMethod.POST, "/api/reservations/*/cancel").hasAnyRole("SOLICITANTE", "LABORATORISTA")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, exception) -> response.sendError(HttpStatus.FORBIDDEN.value())))
                .formLogin(form -> form.successHandler(loginSuccess)
                        .failureHandler(new SimpleUrlAuthenticationFailureHandler() {
                            @Override public void onAuthenticationFailure(jakarta.servlet.http.HttpServletRequest request,
                                    jakarta.servlet.http.HttpServletResponse response,
                                    org.springframework.security.core.AuthenticationException exception) throws java.io.IOException {
                                response.sendError(HttpStatus.UNAUTHORIZED.value(), "Credenciales inválidas.");
                            }
                        }))
                .logout(logout -> logout.logoutSuccessHandler(logoutSuccess))
                .build();
    }
}
