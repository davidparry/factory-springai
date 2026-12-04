package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * The fixed facts a notice about a request carries: what is needed, where, the rule that fired, the
 * expiry and, when it opened, the link. Model output, requirements and answers stay behind the link.
 *
 * @param linkWork names the link's index context, where deliveries are recorded
 * @param link the link to the request's page; empty on a decided notice
 * @param outcome what was decided; empty on an opened notice
 * @param inboxes the inbox names to tell; empty for the environment's default inboxes
 */
public record HumanNotice(WorkId work, String request, String kind, String agent, String step, String rule,
        String title, long expiresAtMillis, WorkId linkWork, String link, String outcome, List<String> inboxes) {

    public HumanNotice {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(rule, "rule");
        title = title == null ? "" : title;
        Objects.requireNonNull(linkWork, "linkWork");
        link = link == null ? "" : link;
        outcome = outcome == null ? "" : outcome;
        inboxes = inboxes == null ? List.of() : List.copyOf(inboxes);
    }

    /** {@code opened} or {@code decided}. */
    public String event() {
        return this.outcome.isEmpty() ? "opened" : "decided";
    }

    /** Leaves the link out: it is a capability. */
    @Override
    public String toString() {
        return "HumanNotice[work=%s, request=%s, kind=%s, agent=%s, step=%s, rule=%s, event=%s, inboxes=%s]"
                .formatted(this.work, this.request, this.kind, this.agent, this.step, this.rule, event(),
                        this.inboxes);
    }
}
