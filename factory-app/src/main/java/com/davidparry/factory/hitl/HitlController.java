package com.davidparry.factory.hitl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.adapter.human.AnswerProblem;
import com.davidparry.factory.adapter.human.AnswerReader;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.HumanRequestStatus;
import com.davidparry.factory.domain.run.RunCoordinator;
import com.davidparry.factory.domain.run.RunRequest;
import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The page a person answers a request on calls this, with the link's GUID as a bearer token. Every
 * unknown or malformed token gets the same 404. Opening a request never writes, because mail and
 * chat scanners open links on their own. An answer is checked against the request's schema,
 * recorded once, and answered 202 before the run goes on, because a pass can take minutes; sending
 * it again with the same {@code Idempotency-Key} and body returns the recorded decision.
 *
 * <p>Errors are RFC 9457 problem details with a {@code code}: 404 {@code not-found}, 409
 * {@code answered}, {@code closed} or {@code in-flight}, 410 {@code expired}, 413
 * {@code too-large}, 422 {@code invalid} with each field's JSON Pointer, or {@code key-reused}, and
 * 400 {@code idempotency-key}. This path sits outside the admin and run tokens.
 */
@RestController
@RequestMapping("/api/hitl/request")
public class HitlController {

    static final int MAX_BODY = 32 * 1024;

    private static final Logger LOG = LoggerFactory.getLogger(HitlController.class);

    private static final Pattern BEARER = Pattern.compile("(?i)bearer\\s+(\\S+)\\s*");

    private static final Pattern KEY = Pattern.compile("[\\x21-\\x7e]{1,255}");

    private final HumanDesk desk;

    private final AnswerReader reader;

    private final RunCoordinator runs;

    private final Executor executor;

    private final JsonMapper json;

    public HitlController(HumanDesk desk, AnswerReader reader, RunCoordinator runs,
            @Qualifier("applicationTaskExecutor") Executor executor, JsonMapper json) {
        this.desk = desk;
        this.reader = reader;
        this.runs = runs;
        this.executor = executor;
        this.json = json;
    }

    /** The request the bearer token opens, as the board has it now. */
    @GetMapping
    public ResponseEntity<?> request(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization) {
        Optional<HumanDesk.Found> found = token(authorization).flatMap(this.desk::find);
        if (found.isEmpty()) {
            return notFound();
        }
        return ResponseEntity.ok(view(found.get()));
    }

    /** Records a person's answer to the request the bearer token opens, once. */
    @PostMapping("/answer")
    public ResponseEntity<?> answer(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization, @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest http) throws IOException {
        if (key == null || !KEY.matcher(key).matches()) {
            return problem(HttpStatus.BAD_REQUEST, "idempotency-key",
                    "Send an Idempotency-Key header of up to 255 visible characters, the same on every retry");
        }
        Optional<String> token = token(authorization);
        Optional<HumanDesk.Found> found = token.flatMap(this.desk::find);
        if (found.isEmpty()) {
            return notFound();
        }
        Optional<String> body = body(http);
        if (body.isEmpty()) {
            return problem(HttpStatus.CONTENT_TOO_LARGE, "too-large", "An answer is at most 32 KB");
        }
        HumanDesk.Found request = found.get();
        AnswerReader.Read read = this.reader.read(request.request(), body.get());
        if (read instanceof AnswerReader.Read.Invalid invalid) {
            return request.status() == HumanRequestStatus.OPEN ? invalid(invalid.problems()) : state(request);
        }
        AnswerReader.Read.Valid answer = (AnswerReader.Read.Valid) read;
        HumanDesk.Decided decided = this.desk.decide(token.get(), new HumanDesk.Submission(key, answer.fingerprint(),
                answer.outcome(), answer.note(), answer.answer()));
        return switch (decided) {
            case HumanDesk.Decided.Recorded recorded -> {
                drive(recorded.found());
                yield ResponseEntity.status(HttpStatus.ACCEPTED).body(view(recorded.found(), recorded.decision()));
            }
            case HumanDesk.Decided.Replayed replayed -> ResponseEntity.ok(view(replayed.found(), replayed.decision()));
            case HumanDesk.Decided.Answered answered -> state(answered.found());
            case HumanDesk.Decided.KeyReused reused -> problem(HttpStatus.UNPROCESSABLE_CONTENT, "key-reused",
                    "This Idempotency-Key was sent before with a different answer");
            case HumanDesk.Decided.Expired expired -> state(expired.found());
            case HumanDesk.Decided.Closed closed -> state(closed.found());
            case HumanDesk.Decided.Refused refused -> invalid(List.of(new AnswerProblem("/" + refused.field(),
                    "enum", "the request does not offer this " + refused.field())));
            case HumanDesk.Decided.NotFound missing -> notFound();
            case HumanDesk.Decided.Busy busy -> problem(HttpStatus.CONFLICT, "in-flight",
                    "Another answer to this request is being recorded; read the request again");
        };
    }

    private void drive(HumanDesk.Found found) {
        try {
            this.executor.execute(() -> {
                try {
                    this.runs.run(new RunRequest(found.work(), List.of()));
                }
                catch (RuntimeException ex) {
                    LOG.warn("Run did not go on after a decision: work={}, request={}", found.work(),
                            found.request().id(), ex);
                }
            });
        }
        catch (RuntimeException ex) {
            LOG.warn("Run not started after a decision: work={}, request={}", found.work(), found.request().id());
        }
    }

    private Map<String, Object> view(HumanDesk.Found found) {
        return view(found, found.decision().orElse(null));
    }

    private Map<String, Object> view(HumanDesk.Found found, HumanDecision decision) {
        HumanRequest request = found.request();
        HumanRequestStatus status = decision == null ? found.status() : HumanRequestStatus.ANSWERED;
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", request.id());
        view.put("status", status.code());
        view.put("kind", request.kind());
        view.put("title", request.title());
        view.put("agent", request.agent());
        view.put("step", request.step());
        view.put("contentHtml", request.contentHtml());
        view.put("schema", this.json.readTree(request.schema()));
        view.put("ui", this.json.readTree(request.ui()));
        view.put("outcomes", request.outcomes());
        view.put("openedAt", Instant.ofEpochMilli(request.openedAtMillis()).toString());
        view.put("expiresAt", Instant.ofEpochMilli(request.expiresAtMillis()).toString());
        if (decision != null) {
            Map<String, Object> recorded = new LinkedHashMap<>();
            recorded.put("outcome", decision.outcome());
            recorded.put("answer", answer(decision));
            recorded.put("decidedAt", Instant.ofEpochMilli(decision.decidedAtMillis()).toString());
            view.put("decision", recorded);
        }
        return view;
    }

    private JsonNode answer(HumanDecision decision) {
        return this.json.readTree(decision.answer() == null || decision.answer().isBlank() ? "{}" : decision.answer());
    }

    /** The reply for a request that is no longer open. */
    private static ResponseEntity<ProblemDetail> state(HumanDesk.Found found) {
        return switch (found.decision().isPresent() ? HumanRequestStatus.ANSWERED : found.status()) {
            case ANSWERED -> problem(HttpStatus.CONFLICT, "answered", "This request has been answered");
            case EXPIRED -> problem(HttpStatus.GONE, "expired", "This request has expired");
            case CLOSED -> problem(HttpStatus.CONFLICT, "closed", "The run has moved on from this request");
            case OPEN -> problem(HttpStatus.CONFLICT, "in-flight", "Read the request again");
        };
    }

    private static ResponseEntity<ProblemDetail> invalid(List<AnswerProblem> problems) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
                "The answer does not match the request's form");
        detail.setProperty("code", "invalid");
        detail.setProperty("errors", problems.stream().map(problem -> Map.of("pointer", problem.pointer(),
                "keyword", problem.keyword(), "message", problem.message())).toList());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(detail);
    }

    private static ResponseEntity<ProblemDetail> notFound() {
        return problem(HttpStatus.NOT_FOUND, "not-found", "No request opens with this link");
    }

    static ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String message) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setProperty("code", code);
        return ResponseEntity.status(status).body(detail);
    }

    private static Optional<String> token(String authorization) {
        if (authorization == null) {
            return Optional.empty();
        }
        Matcher matcher = BEARER.matcher(authorization);
        return matcher.matches() ? Optional.of(matcher.group(1)) : Optional.empty();
    }

    /** The body as UTF-8, or empty when it is over {@link #MAX_BODY}. */
    private static Optional<String> body(HttpServletRequest http) throws IOException {
        if (http.getContentLengthLong() > MAX_BODY) {
            return Optional.empty();
        }
        try (InputStream in = http.getInputStream()) {
            byte[] bytes = in.readNBytes(MAX_BODY + 1);
            return bytes.length > MAX_BODY ? Optional.empty()
                    : Optional.of(new String(bytes, StandardCharsets.UTF_8));
        }
    }
}
