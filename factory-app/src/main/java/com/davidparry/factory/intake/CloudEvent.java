package com.davidparry.factory.intake;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RiskTier;

/**
 * A CloudEvents 1.0 event, in structured JSON, that starts a run or answers one. Its type is
 * {@code com.davidparry.factory.run.start} or {@code com.davidparry.factory.run.answer}, its subject
 * is the work's id, and its data holds the text: the requirements, or the answer. A start's data may
 * also name the run's memory contexts, owner, risk tier and the contexts to publish to, as
 * {@code POST /api/runs} does. Events
 * with the same source and id are the same event, as CloudEvents defines it, so those two are the
 * delivery's key. Other attributes and extensions are read past.
 *
 * @param data what the event carries, which may be left out
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CloudEvent(String specversion, String id, String source, String type, String subject, Data data) {

    /** The type of an event that starts a run. */
    public static final String START = "com.davidparry.factory.run.start";

    /** The type of an event that answers a run waiting for answers. */
    public static final String ANSWER = "com.davidparry.factory.run.answer";

    /**
     * The start or answer this event delivers. An event that is not version 1.0, lacks a source, id,
     * subject or type, has another type, or names a risk tier this factory does not have is refused
     * with {@code IllegalArgumentException}.
     */
    public Delivery delivery() {
        if (!"1.0".equals(this.specversion)) {
            throw new IllegalArgumentException("A CloudEvent has specversion 1.0");
        }
        String key = "event\n" + required(this.source, "a source") + "\n" + required(this.id, "an id");
        WorkId work = new WorkId(required(this.subject, "a subject, the work's id"));
        Data given = this.data == null ? new Data(null, null, null, null) : this.data;
        IntakeMessage message = switch (required(this.type, "a type")) {
            case START -> new IntakeMessage(work, IntakeMessage.Kind.START, given.text(), given.contexts(),
                    given.owner(), tier(given.riskTier()), null, given.publishTo());
            case ANSWER -> new IntakeMessage(work, IntakeMessage.Kind.ANSWER, given.text(), List.of());
            default -> throw new IllegalArgumentException(
                    "A CloudEvent of type %s neither starts nor answers a run; send %s or %s".formatted(this.type,
                            START, ANSWER));
        };
        return new Delivery(key, message);
    }

    private static String required(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A CloudEvent needs " + what);
        }
        return value;
    }

    private static RiskTier tier(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return RiskTier.parse(raw).orElseThrow(() -> new IllegalArgumentException("A risk tier is low, medium or high"));
    }

    /**
     * What an event carries.
     *
     * @param text a start's requirements, or the answer
     * @param contexts the memory contexts a start's run begins with
     * @param owner who owns a start's run, or none for the deployment's owner
     * @param riskTier a start's risk tier, {@code low}, {@code medium} or {@code high}, or none for low
     * @param publishTo the contexts a start's run asks to add what it learned to
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(String text, List<String> contexts, String owner, String riskTier, List<String> publishTo) {

        /** Data that asks to publish nowhere in particular. */
        public Data(String text, List<String> contexts, String owner, String riskTier) {
            this(text, contexts, owner, riskTier, null);
        }
    }
}
