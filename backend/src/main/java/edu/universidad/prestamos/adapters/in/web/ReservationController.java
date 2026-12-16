package edu.universidad.prestamos.adapters.in.web;

import edu.universidad.prestamos.application.ApproveReservation;
import edu.universidad.prestamos.application.ReservationQueries;
import edu.universidad.prestamos.application.ReservationWorkflow;
import edu.universidad.prestamos.application.SubmitReservation;
import edu.universidad.prestamos.domain.Reservation;
import edu.universidad.prestamos.domain.ReservationPeriod;
import edu.universidad.prestamos.domain.ReservationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final SubmitReservation submit;
    private final ApproveReservation approve;
    private final ReservationWorkflow workflow;
    private final ReservationQueries queries;
    private final Clock clock;

    public ReservationController(SubmitReservation submit, ApproveReservation approve,
            ReservationWorkflow workflow, ReservationQueries queries, Clock clock) {
        this.submit = submit; this.approve = approve; this.workflow = workflow; this.queries = queries;
        this.clock = clock;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(Authentication auth, @Valid @RequestBody CreateRequest request) {
        var period = new ReservationPeriod(request.start(), request.end());
        return ReservationResponse.from(submit.execute(userId(auth), request.unitId(), period, request.reason(), Instant.now(clock)));
    }

    @GetMapping
    public List<ReservationResponse> list(Authentication auth,
            @RequestParam(required=false) ReservationStatus status,
            @RequestParam(required=false) UUID unitId,
            @RequestParam(required=false) UUID requesterId,
            @RequestParam(required=false) Instant from,
            @RequestParam(required=false) Instant to) {
        if ((from == null) != (to == null)) throw new IllegalArgumentException("Debe indicar el inicio y fin del filtro de fechas.");
        return queries.list(userId(auth), isLab(auth), status, unitId, requesterId, from, to)
                .stream().map(ReservationResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ReservationResponse get(Authentication auth, @PathVariable UUID id) {
        Reservation request = queries.get(id, userId(auth), isLab(auth));
        return ReservationResponse.from(request);
    }

    @GetMapping("/{id}/history")
    public List<HistoryResponse> history(Authentication auth, @PathVariable UUID id) {
        return queries.history(id, userId(auth), isLab(auth)).stream().map(HistoryResponse::from).toList();
    }

    @PostMapping("/{id}/approve") public ReservationResponse approve(Authentication auth, @PathVariable UUID id) {
        return ReservationResponse.from(approve.execute(id, userId(auth), Instant.now(clock)));
    }
    @PostMapping("/{id}/reject") public ReservationResponse reject(Authentication auth, @PathVariable UUID id) {
        return ReservationResponse.from(workflow.reject(id, userId(auth), Instant.now(clock)));
    }
    @PostMapping("/{id}/cancel") public ReservationResponse cancel(Authentication auth, @PathVariable UUID id) {
        return ReservationResponse.from(workflow.cancelOwn(id, userId(auth), Instant.now(clock)));
    }
    @PostMapping("/{id}/deliver") public ReservationResponse deliver(Authentication auth, @PathVariable UUID id) {
        return ReservationResponse.from(workflow.deliver(id, userId(auth), Instant.now(clock)));
    }
    @PostMapping("/{id}/return") public ReservationResponse returnUnit(Authentication auth, @PathVariable UUID id) {
        return ReservationResponse.from(workflow.returnUnit(id, userId(auth), Instant.now(clock)));
    }

    private static boolean isLab(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> "ROLE_LABORATORISTA".equals(a.getAuthority()));
    }
    private static UUID userId(Authentication auth) {
        return UUID.nameUUIDFromBytes(("synthetic-user:" + auth.getName()).getBytes(StandardCharsets.UTF_8));
    }

    public record CreateRequest(@NotNull UUID unitId, @NotNull Instant start, @NotNull Instant end,
                                @Size(max=2000) String reason) {}
    public record ReservationResponse(UUID id, UUID unitId, UUID requesterId, Instant start, Instant end,
                                      String reason, ReservationStatus status, Instant approvedAt,
                                      Instant rejectedAt, Instant cancelledAt, Instant deliveredAt, Instant returnedAt) {
        static ReservationResponse from(Reservation r) {
            return new ReservationResponse(r.id(), r.unitId(), r.requesterId(), r.period().start(), r.period().end(),
                    r.reason(), r.status(), r.approvedAt(), r.rejectedAt(), r.cancelledAt(), r.deliveredAt(), r.returnedAt());
        }
    }
    public record HistoryResponse(String event, Instant occurredAt, UUID actorId) {
        static HistoryResponse from(edu.universidad.prestamos.domain.ReservationHistoryEntry e) {
            return new HistoryResponse(e.event(), e.occurredAt(), e.actorId());
        }
    }
}
