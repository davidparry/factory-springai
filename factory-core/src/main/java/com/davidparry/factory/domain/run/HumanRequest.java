package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

/**
 * One entry of the {@code human-requests} slice: what the run asked a person, copied from the rule
 * that fired so editing the pack does not change an open request. Times are epoch millis because
 * board payloads stay free of java.time. The link's token is never stored; its hash is, in a
 * {@link HumanLink} entry beside this one.
 *
 * @param id the request's id, a random GUID
 * @param kind {@code review} or {@code failure}
 * @param rule the condition that fired: {@code always}, {@code output}, {@code failed} or {@code tries}
 * @param position the rule's place in the pack's {@code ask} list, from 1
 * @param reason why a failure request opened, such as {@code schema-invalid} or
 *        {@code clarification-rounds}; empty for a review
 * @param tries failed tries in a row when it opened; 0 for a review
 * @param attempt the board sequence of the successful attempt under review; 0 for a failure
 * @param title one line naming what is needed, for the page and the notices
 * @param contentHtml the rendered page, with every board value escaped
 * @param schema the JSON Schema an answer must match
 * @param ui the form hints, an RJSF uiSchema
 * @param outcomes the outcome codes the request offers
 * @param inboxes the inbox names told about it; empty for the environment's default inboxes
 */
public record HumanRequest(String id, String agent, String step, String kind, String rule, int position,
        String reason, int tries, long attempt, String title, String contentHtml, String schema, String ui,
        List<String> outcomes, List<String> inboxes, long openedAtMillis, long expiresAtMillis) {

    public HumanRequest {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(rule, "rule");
        reason = reason == null ? "" : reason;
        title = title == null ? "" : title;
        contentHtml = contentHtml == null ? "" : contentHtml;
        Objects.requireNonNull(schema, "schema");
        ui = ui == null ? "{}" : ui;
        outcomes = outcomes == null ? List.of() : List.copyOf(outcomes);
        inboxes = inboxes == null ? List.of() : List.copyOf(inboxes);
        if (outcomes.isEmpty()) {
            throw new IllegalArgumentException("A request offers at least one outcome");
        }
        if (openedAtMillis < 0 || expiresAtMillis <= openedAtMillis) {
            throw new IllegalArgumentException("A request expires after it opens");
        }
    }

    /** Whether the request is a review of a successful try. */
    public boolean review() {
        return "review".equals(this.kind);
    }

    /** The reason a waiting run records while this request is open. */
    public String waitingReason() {
        return review() ? "awaiting-approval" : "awaiting-decision";
    }

    /** Leaves the page and the schema out: the page can quote a model's output. */
    @Override
    public String toString() {
        return "HumanRequest[id=%s, agent=%s, step=%s, kind=%s, rule=%s, position=%d, reason=%s, tries=%d]"
                .formatted(this.id, this.agent, this.step, this.kind, this.rule, this.position, this.reason,
                        this.tries);
    }
}
