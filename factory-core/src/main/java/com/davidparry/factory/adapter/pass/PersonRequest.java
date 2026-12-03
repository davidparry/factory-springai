package com.davidparry.factory.adapter.pass;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.hitl.AbstractAwaitable;
import com.embabel.agent.core.hitl.ResponseImpact;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanRequest;

/**
 * What a run waits on while a person decides request {@link #getPayload()}. The person's decision
 * goes on the blackboard beside it, so the waiting run can be saved with it, and resuming the run
 * {@linkplain #settle settles} the request: the decision sends the run where its
 * {@link Stage.AwaitingPerson} says. A {@code reject} fails it, an {@code approve} goes on, and a
 * {@code proceed} or a {@code needs-info} reruns the step, each through the screen first because a
 * decision's note is a person's text. A request nobody answered in time escalates the run.
 */
public final class PersonRequest extends AbstractAwaitable<String, PersonRequest.Answer> {

    static final String REJECTED = "rejected-by-person";

    static final String EXPIRED = "decision-expired";

    @JsonCreator
    public PersonRequest(@JsonProperty("payload") String payload, @JsonProperty("id") String id,
            @JsonProperty("timestamp") Instant timestamp) {
        super(Objects.requireNonNull(payload, "payload"), id == null ? UUID.randomUUID().toString() : id,
                timestamp == null ? Instant.now() : timestamp, true);
    }

    public PersonRequest(String request) {
        this(request, null, null);
    }

    /**
     * Answers this request with the decision on the blackboard, or as expired once {@code nowMillis}
     * is past its expiry. False while it is still open.
     */
    boolean settle(AgentProcess process, long nowMillis) {
        Optional<HumanDecision> decision = process.objectsOfType(HumanDecision.class).stream()
                .filter(decided -> decided.request().equals(getPayload()))
                .findFirst();
        if (decision.isPresent()) {
            return onResponse(Answer.of(this, decision.get()), process) == ResponseImpact.UPDATED;
        }
        boolean expired = process.objectsOfType(HumanRequest.class).stream()
                .anyMatch(request -> request.id().equals(getPayload()) && nowMillis >= request.expiresAtMillis());
        return expired && onResponse(Answer.expired(this), process) == ResponseImpact.UPDATED;
    }

    @Override
    public ResponseImpact onResponse(Answer answer, AgentProcess process) {
        Stage.AwaitingPerson waiting = process.objectsOfType(Stage.AwaitingPerson.class).stream()
                .filter(stage -> stage.request().equals(getPayload()))
                .reduce((first, second) -> second)
                .orElse(null);
        if (waiting == null) {
            return ResponseImpact.UNCHANGED;
        }
        process.hide(this);
        process.objectsOfType(Stage.class).forEach(process::hide);
        if (answer.decision() == null) {
            process.addObject(new Stage.Escalated(EXPIRED));
            return ResponseImpact.UPDATED;
        }
        HumanDecision decision = answer.decision();
        if (!process.objectsOfType(HumanDecision.class).contains(decision)) {
            process.addObject(decision);
        }
        Stage next = switch (HumanOutcome.of(decision.outcome()).orElse(HumanOutcome.REJECT)) {
            case REJECT -> new Stage.Failed(REJECTED);
            case APPROVE -> new Stage.Screening(0, waiting.approved().again());
            case PROCEED, NEEDS_INFO -> new Stage.Screening(0, waiting.rerun().again());
        };
        process.addObject(next);
        return ResponseImpact.UPDATED;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PersonRequest request && request.getId().equals(getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }

    @Override
    public String toString() {
        return "PersonRequest[request=" + getPayload() + "]";
    }

    /**
     * A person's decision on the request, or its expiry when {@code decision} is null.
     *
     * @param awaitableId the {@link PersonRequest} it answers
     */
    public record Answer(String id, String awaitableId, Instant timestamp, HumanDecision decision)
            implements com.embabel.agent.core.hitl.AwaitableResponse {

        public Answer {
            id = id == null ? UUID.randomUUID().toString() : id;
            Objects.requireNonNull(awaitableId, "awaitableId");
            timestamp = timestamp == null ? Instant.now() : timestamp;
        }

        /** {@code decision} on the request {@code request} waits on. */
        public static Answer of(PersonRequest request, HumanDecision decision) {
            return new Answer(null, request.getId(), null, Objects.requireNonNull(decision, "decision"));
        }

        /** Nobody decided {@code request} before it expired. */
        public static Answer expired(PersonRequest request) {
            return new Answer(null, request.getId(), null, null);
        }

        @Override
        public String getId() {
            return this.id;
        }

        @Override
        public String getAwaitableId() {
            return this.awaitableId;
        }

        @Override
        public Instant getTimestamp() {
            return this.timestamp;
        }

        @Override
        public boolean persistent() {
            return true;
        }
    }
}
