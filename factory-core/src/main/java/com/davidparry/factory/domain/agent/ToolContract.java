package com.davidparry.factory.domain.agent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * How many times each of an agent's tools must actually run before the attempt's reply is accepted,
 * and how many times each may run in one model call before the next call of it is refused. An
 * empty contract asks for nothing and limits nothing.
 */
public record ToolContract(Map<ToolId, Integer> minimums, Map<ToolId, Integer> maximums) {

    /** The check a pack with a contract that is not empty has bound, by the id a rule names it with. */
    public static final CheckId CHECK = new CheckId("tool-contract");

    public ToolContract {
        minimums = counts(minimums, "minimum");
        maximums = counts(maximums, "maximum");
        for (Map.Entry<ToolId, Integer> maximum : maximums.entrySet()) {
            Integer minimum = minimums.get(maximum.getKey());
            if (minimum != null && minimum > maximum.getValue()) {
                throw new IllegalArgumentException("tool '%s' needs at least %d calls but allows at most %d"
                        .formatted(maximum.getKey(), minimum, maximum.getValue()));
            }
        }
    }

    /** A contract of minimums alone. */
    public ToolContract(Map<ToolId, Integer> minimums) {
        this(minimums, Map.of());
    }

    public static ToolContract none() {
        return new ToolContract(Map.of());
    }

    public boolean isEmpty() {
        return this.minimums.isEmpty() && this.maximums.isEmpty();
    }

    /** How many times {@code tool} may run in one model call, or 0 when it has no limit. */
    public int maximum(ToolId tool) {
        return this.maximums.getOrDefault(tool, 0);
    }

    /** Fails when a minimum or a maximum names a tool this agent does not have. */
    public ToolContract checkedAgainst(List<ToolId> tools) {
        List<ToolId> allowed = tools == null ? List.of() : tools;
        Set<ToolId> limited = new LinkedHashSet<>(this.minimums.keySet());
        limited.addAll(this.maximums.keySet());
        List<ToolId> unknown = limited.stream().filter(tool -> !allowed.contains(tool)).toList();
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException(
                    "tool limits %s are not tools of this agent; tools are %s".formatted(unknown, allowed));
        }
        return this;
    }

    /** Tools called fewer times than required, in the contract's order. */
    public List<Shortfall> unmet(Map<ToolId, Integer> counts) {
        Map<ToolId, Integer> actual = counts == null ? Map.of() : counts;
        List<Shortfall> shortfalls = new ArrayList<>();
        for (Map.Entry<ToolId, Integer> entry : this.minimums.entrySet()) {
            int got = actual.getOrDefault(entry.getKey(), 0);
            if (got < entry.getValue()) {
                shortfalls.add(new Shortfall(entry.getKey(), got, entry.getValue()));
            }
        }
        return List.copyOf(shortfalls);
    }

    private static Map<ToolId, Integer> counts(Map<ToolId, Integer> counts, String kind) {
        Map<ToolId, Integer> copy = new LinkedHashMap<>();
        if (counts != null) {
            for (Map.Entry<ToolId, Integer> entry : counts.entrySet()) {
                ToolId tool = Objects.requireNonNull(entry.getKey(), "tool");
                Integer count = entry.getValue();
                if (count == null || count < 1) {
                    throw new IllegalArgumentException("tool '%s' needs a %s of at least 1".formatted(tool, kind));
                }
                copy.put(tool, count);
            }
        }
        return Collections.unmodifiableMap(copy);
    }

    /** One tool that ran fewer times than its minimum. {@code detail} is {@code board 0/1}. */
    public record Shortfall(ToolId tool, int actual, int required) {

        public Shortfall {
            Objects.requireNonNull(tool, "tool");
        }

        public String detail() {
            return this.tool + " " + this.actual + "/" + this.required;
        }
    }
}
