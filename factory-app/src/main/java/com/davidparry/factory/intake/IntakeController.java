package com.davidparry.factory.intake;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.run.IntakeInbox;

/**
 * Work that arrives as an event: a CloudEvents 1.0 event at {@code POST /api/intake/events}, or an
 * Alertmanager v4 webhook at {@code POST /api/intake/alertmanager}, both behind
 * {@code factory.runs.token}. Every delivery is validated before any is stored. The board keeps
 * each accepted message and its deduplication marker together; the caller gets 202 without waiting
 * for a run. A delivery already taken is listed as a duplicate. The body names the works, never
 * their text.
 */
@RestController
@ConditionalOnBooleanProperty("factory.intake.enabled")
@RequestMapping("/api/intake")
public class IntakeController {

    private final IntakeInbox inbox;

    public IntakeController(IntakeInbox inbox) {
        this.inbox = Objects.requireNonNull(inbox, "inbox");
    }

    /** Queues the start or answer a CloudEvent delivers. */
    @PostMapping(path = "/events", consumes = { "application/cloudevents+json", MediaType.APPLICATION_JSON_VALUE })
    public ResponseEntity<Receipt> event(@RequestBody CloudEvent event) {
        return take(List.of(event.delivery()));
    }

    /** Queues a start for each firing alert of an Alertmanager webhook. */
    @PostMapping(path = "/alertmanager", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Receipt> alerts(@RequestBody AlertmanagerPayload payload) {
        return take(payload.deliveries());
    }

    /** A request the intake does not take, as a problem detail whose detail is the reason, never its text. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail refused(IllegalArgumentException refused) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refused.getMessage());
    }

    private ResponseEntity<Receipt> take(List<Delivery> deliveries) {
        List<Boolean> accepted = this.inbox.enqueue(deliveries.stream()
                .map(delivery -> new IntakeInbox.Delivery(delivery.key(), delivery.message())).toList());
        List<String> queued = new ArrayList<>();
        List<String> duplicates = new ArrayList<>();
        for (int i = 0; i < deliveries.size(); i++) {
            String work = deliveries.get(i).message().work().value();
            (accepted.get(i) ? queued : duplicates).add(work);
        }
        return ResponseEntity.accepted().body(new Receipt(queued, duplicates));
    }

    /**
     * What a request left on the run intake, by work id.
     *
     * @param queued the works a new delivery was queued for
     * @param duplicates the works whose delivery had already been taken, so nothing was queued
     */
    public record Receipt(List<String> queued, List<String> duplicates) {
    }
}
