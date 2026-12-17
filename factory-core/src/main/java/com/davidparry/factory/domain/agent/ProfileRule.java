package com.davidparry.factory.domain.agent;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One rule of a profile: what an agent must, should or may do, for every agent or for the ones
 * named. A hard constraint names the checks that enforce it, because its text is not sent to the
 * model; a rule of another kind may name checks too, which then must be bound like a pack's.
 *
 * @param agents the agents the rule is for; empty for every agent
 * @param checks the checks that enforce the rule; at least one for a hard constraint
 */
public record ProfileRule(String id, RuleKind kind, String text, List<AgentId> agents, List<CheckId> checks) {

    private static final Pattern ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    public ProfileRule {
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    "A rule id is lowercase words joined by dashes, such as cite-criteria, not '" + id + "'");
        }
        Objects.requireNonNull(kind, "kind");
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Rule '" + id + "' needs a text");
        }
        text = text.strip();
        agents = agents == null ? List.of() : List.copyOf(agents);
        checks = checks == null ? List.of() : List.copyOf(checks);
        if (kind == RuleKind.HARD_CONSTRAINT && checks.isEmpty()) {
            throw new IllegalArgumentException(
                    "Rule '" + id + "' is a hard constraint, so it names the checks that enforce it");
        }
        if (new HashSet<>(agents).size() != agents.size() || new HashSet<>(checks).size() != checks.size()) {
            throw new IllegalArgumentException("Rule '" + id + "' lists an agent or a check more than once");
        }
    }

    /** Whether the rule is for {@code agent}. */
    public boolean appliesTo(AgentId agent) {
        return this.agents.isEmpty() || this.agents.contains(agent);
    }

    /** Whether the rule is for every agent {@code other} is for, and more. */
    boolean coversAgentsOf(ProfileRule other) {
        return this.agents.isEmpty() || !other.agents.isEmpty() && this.agents.containsAll(other.agents);
    }
}
