package com.davidparry.factory.admin;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import tools.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.adapter.human.AnswerProblem;
import com.davidparry.factory.adapter.human.AnswerReader;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.HumanRequestStatus;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunRequest;

/**
 * The requests a run asked people, for the admin work page: where each stands, its decision, who
 * it came through, and how each notice about it went. New links for an open request make its older
 * links stop working: each of the request's inboxes is sent one of its own again, and one issued to
 * the person whose admin token asked is shown here once, for a lost notice or for trying the page
 * locally. An answer posted here is the same decision the request page records, by the person the
 * admin token names, or {@code local} while the API is open: the question stays on the request, and
 * the note is what the step reads when it runs again.
 */
@RestController
@RequestMapping("/api/admin/works/{work}/human-requests")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class HumanRequestController {

    private static final Logger LOG = LoggerFactory.getLogger(HumanRequestController.class);

    private static final Pattern KEY = Pattern.compile("[\\x21-\\x7e]{1,255}");

    private final HumanDesk desk;

    private final AnswerReader reader;

    private final RunDriver runs;

    private final java.util.concurrent.Executor executor;

    public HumanRequestController(HumanDesk desk, AnswerReader reader, RunDriver runs,
            @Qualifier("applicationTaskExecutor") java.util.concurrent.Executor executor) {
        this.desk = desk;
        this.reader = reader;
        this.runs = runs;
        this.executor = executor;
    }

    /** Every request on {@code work}, oldest first. */
    @GetMapping
    public List<RequestView> requests(@PathVariable String work) {
        return this.desk.requests(new WorkId(work)).stream().map(HumanRequestController::view).toList();
    }

    /** A new link for the open request {@code id}; no link when the request is no longer open. */
    @PostMapping("/{id}/link")
    public LinkView link(@PathVariable String work, @PathVariable String id, HttpServletRequest http) {
        HumanDesk.Reissued reissued = this.desk.reissue(new WorkId(work), id, person(http))
                .orElseThrow(() -> new AdminController.NotFound("No request " + id + " on work " + work));
        return new LinkView(reissued.request().id(), reissued.status().code(), reissued.link());
    }

    private static String person(HttpServletRequest http) {
        return AdminTokenFilter.person(http).orElse(AdminTokenFilter.OPEN);
    }

    /**
     * Records an answer to the open request {@code id}. The body is the request's form, checked
     * against the schema it was opened with. The same idempotency key and body returns the recorded
     * answer. A recorded answer starts the run again.
     */
    @PostMapping("/{id}/answer")
    public ResponseEntity<?> answer(@PathVariable String work, @PathVariable String id,
            @RequestHeader(value = "Idempotency-Key", required = false) String key, @RequestBody JsonNode body,
            HttpServletRequest http) {
        if (key == null || !KEY.matcher(key).matches()) {
            return problem(HttpStatus.BAD_REQUEST, "Send an Idempotency-Key header of up to 255 visible characters");
        }
        WorkId workId = new WorkId(work);
        Optional<HumanRequest> request = this.desk.requests(workId).stream()
                .map(overview -> overview.request())
                .filter(candidate -> candidate.id().equals(id))
                .findFirst();
        if (request.isEmpty()) {
            throw new AdminController.NotFound("No request " + id + " on work " + work);
        }
        AnswerReader.Read read = this.reader.read(request.get(), body.toString());
        if (read instanceof AnswerReader.Read.Invalid invalid) {
            return invalid(invalid.problems());
        }
        AnswerReader.Read.Valid answer = (AnswerReader.Read.Valid) read;
        return reply(workId, id, this.desk.answer(workId, id, new HumanDesk.Submission(key, answer.fingerprint(),
                answer.outcome(), answer.note(), answer.answer()), person(http)));
    }

    /** The HTTP reply for a decision the desk already made. */
    ResponseEntity<?> reply(WorkId work, String id, HumanDesk.Decided decided) {
        return switch (decided) {
            case HumanDesk.Decided.Recorded recorded -> {
                drive(work, id);
                yield ResponseEntity.status(HttpStatus.ACCEPTED).body(view(recorded.found(), recorded.decision()));
            }
            case HumanDesk.Decided.Replayed replayed -> ResponseEntity.ok(view(replayed.found(), replayed.decision()));
            case HumanDesk.Decided.Answered answered -> problem(HttpStatus.CONFLICT, "This request has been answered");
            case HumanDesk.Decided.KeyReused reused -> problem(HttpStatus.UNPROCESSABLE_CONTENT,
                    "This Idempotency-Key was sent before with a different answer");
            case HumanDesk.Decided.Expired expired -> problem(HttpStatus.GONE, "This request has expired");
            case HumanDesk.Decided.Closed closed -> problem(HttpStatus.CONFLICT, "The run has moved on from this request");
            case HumanDesk.Decided.Refused refused -> problem(HttpStatus.UNPROCESSABLE_CONTENT,
                    "The request does not offer this " + refused.field());
            case HumanDesk.Decided.NotFound missing -> {
                throw new AdminController.NotFound("No request " + id + " on work " + work);
            }
            case HumanDesk.Decided.Busy busy -> problem(HttpStatus.CONFLICT,
                    "Another answer to this request is being recorded");
        };
    }

    private void drive(WorkId work, String request) {
        try {
            this.executor.execute(() -> {
                try {
                    this.runs.run(new RunRequest(work, List.of()));
                }
                catch (RuntimeException ex) {
                    LOG.warn("Run did not go on after a decision: work={}, request={}", work, request, ex);
                }
            });
        }
        catch (RuntimeException ex) {
            LOG.warn("Run not started after a decision: work={}, request={}", work, request);
        }
    }

    private static RequestView view(HumanDesk.Found found, HumanDecision decision) {
        return view(new HumanDesk.Overview(found.request(), HumanRequestStatus.ANSWERED, Optional.of(decision),
                List.of()));
    }

    private static RequestView view(HumanDesk.Overview overview) {
        HumanRequest request = overview.request();
        HumanDecision decision = overview.decision().orElse(null);
        return new RequestView(request.id(), overview.status().code(), request.kind(), request.agent(),
                request.step(), request.rule(), request.position(), request.reason(), request.tries(),
                request.title(), request.contentHtml(), request.outcomes(), request.inboxes(),
                at(request.openedAtMillis()), at(request.expiresAtMillis()),
                decision == null ? null : decision.outcome(), decision == null ? null : decision.note(),
                decision == null ? null : at(decision.decidedAtMillis()), decision == null ? null : decision.by(),
                overview.deliveries().stream().map(HumanRequestController::view).toList());
    }

    private static DeliveryView view(HumanDelivery delivery) {
        return new DeliveryView(delivery.inbox(), delivery.type(), delivery.event(), delivery.outcome(),
                delivery.attempts(), delivery.error(), at(delivery.atMillis()));
    }

    private static String at(long millis) {
        return Instant.ofEpochMilli(millis).toString();
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }

    private static ResponseEntity<ProblemDetail> invalid(List<AnswerProblem> problems) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, problems.getFirst().message());
    }

    /**
     * One request. {@code question} is what the person was asked. {@code response} is the note they
     * sent, which the step reads on the next pass. {@code decidedBy} is who the decision came through:
     * {@code person:<name>} or {@code inbox:<name>}, empty when the decision names nobody.
     */
    public record RequestView(String id, String status, String kind, String agent, String step, String rule,
            int position, String reason, int tries, String title, String question, List<String> outcomes,
            List<String> inboxes, String openedAt, String expiresAt, String outcome, String response,
            String decidedAt, String decidedBy, List<DeliveryView> deliveries) {
    }

    /** How one notice went. */
    public record DeliveryView(String inbox, String type, String event, String outcome, int attempts, String error,
            String at) {
    }

    /**
     * @param link the new link, issued to the person who asked and shown once; {@code null} when the
     *        request is not open
     */
    public record LinkView(String id, String status, String link) {
    }
}
