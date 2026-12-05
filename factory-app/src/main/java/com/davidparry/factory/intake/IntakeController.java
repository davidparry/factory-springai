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

import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RunIntake;
import com.davidparry.factory.domain.run.SeenDeliveries;

/**
 * Work that arrives as an event: a CloudEvents 1.0 event at {@code POST /api/intake/events}, or an
 * Alertmanager v4 webhook at {@code POST /api/intake/alertmanager}, both behind
 * {@code factory.runs.token}. Every start or answer a request carries is checked as the intake pump
 * checks it before any is queued, so a request the pump would refuse queues nothing and gets 400
 * with the reason as a problem detail. Each is then claimed by its key and left on the run intake,
 * and the caller gets 202 without waiting for a run. A delivery claimed before is listed as a
 * duplicate and not queued again; one that could not be queued is released, so the sender's retry
 * is taken. The body names the works, never their text.
 */
@RestController
@ConditionalOnBooleanProperty("factory.intake.enabled")
@RequestMapping("/api/intake")
public class IntakeController {

    private final IntakePump pump;

    private final SeenDeliveries seen;

    private final RunIntake intake;

    public IntakeController(IntakePump pump, SeenDeliveries seen, RunIntake intake) {
        this.pump = Objects.requireNonNull(pump, "pump");
        this.seen = Objects.requireNonNull(seen, "seen");
        this.intake = Objects.requireNonNull(intake, "intake");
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
        deliveries.forEach(delivery -> this.pump.check(delivery.message()));
        List<String> queued = new ArrayList<>();
        List<String> duplicates = new ArrayList<>();
        for (Delivery delivery : deliveries) {
            String work = delivery.message().work().value();
            if (!this.seen.claim(delivery.key(), delivery.message().work())) {
                duplicates.add(work);
                continue;
            }
            try {
                this.intake.send(delivery.message());
            }
            catch (RuntimeException failed) {
                this.seen.release(delivery.key());
                throw failed;
            }
            queued.add(work);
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
