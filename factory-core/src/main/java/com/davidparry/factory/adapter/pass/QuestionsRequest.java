package com.davidparry.factory.adapter.pass;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.hitl.AbstractAwaitable;
import com.embabel.agent.core.hitl.AwaitableResponse;
import com.embabel.agent.core.hitl.ResponseImpact;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What a run waits on while the readiness verdict of a round asks questions. An answer goes on the
 * blackboard as a person's {@link PriorAnswer} and starts the next round with the screen.
 */
public final class QuestionsRequest extends AbstractAwaitable<List<String>, QuestionsRequest.Answered> {

    private final int round;

    @JsonCreator
    public QuestionsRequest(@JsonProperty("round") int round, @JsonProperty("payload") List<String> payload,
            @JsonProperty("id") String id, @JsonProperty("timestamp") Instant timestamp) {
        super(payload == null ? List.of() : List.copyOf(payload), id == null ? UUID.randomUUID().toString() : id,
                timestamp == null ? Instant.now() : timestamp, true);
        this.round = round;
    }

    public QuestionsRequest(int round, List<String> questions) {
        this(round, questions, null, null);
    }

    /** The clarification round whose verdict asked the questions. */
    public int getRound() {
        return this.round;
    }

    @Override
    public ResponseImpact onResponse(Answered answered, AgentProcess process) {
        process.hide(this);
        process.addObject(PriorAnswer.person(answered.text()));
        process.objectsOfType(Stage.class).forEach(process::hide);
        process.addObject(new Stage.Screening(this.round + 1));
        return ResponseImpact.UPDATED;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof QuestionsRequest request && request.getId().equals(getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }

    @Override
    public String toString() {
        return "QuestionsRequest[round=" + this.round + "]";
    }

    /** A person's answer to the questions. */
    public record Answered(String id, String awaitableId, Instant timestamp, String text) implements AwaitableResponse {

        public Answered {
            id = id == null ? UUID.randomUUID().toString() : id;
            Objects.requireNonNull(awaitableId, "awaitableId");
            timestamp = timestamp == null ? Instant.now() : timestamp;
            Objects.requireNonNull(text, "text");
        }

        /** {@code text}, answering {@code request}. */
        public static Answered of(QuestionsRequest request, String text) {
            return new Answered(null, request.getId(), null, text);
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

        /** Leaves the text out: it is a person's free text. */
        @Override
        public String toString() {
            return "Answered[awaitableId=" + this.awaitableId + "]";
        }
    }
}
