package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

/**
 * One rule of a pack's {@code human} block: when it asks a person, what the request shows and
 * accepts, and who hears about it.
 *
 * @param position the rule's place in the pack's {@code ask} list, from 1
 * @param inboxes the inbox names this rule tells, or empty for the pack's list
 */
public record AskRule(int position, AskCondition when, HumanPage page, List<String> inboxes) {

    public AskRule {
        if (position < 1) {
            throw new IllegalArgumentException("Rules are numbered from 1, not " + position);
        }
        Objects.requireNonNull(when, "when");
        Objects.requireNonNull(page, "page");
        inboxes = inboxes == null ? List.of() : List.copyOf(inboxes);
        List<HumanOutcome> allowed = when.kind().outcomes();
        if (!allowed.containsAll(page.outcomes())) {
            throw new IllegalArgumentException("A %s rule offers only %s".formatted(when.code(),
                    allowed.stream().map(HumanOutcome::code).toList()));
        }
        if (page.outcomes().stream().allMatch(outcome -> outcome == HumanOutcome.REJECT)) {
            throw new IllegalArgumentException("A rule needs a way forward besides reject");
        }
    }

    public AskKind kind() {
        return this.when.kind();
    }
}
