package com.davidparry.factory.domain.agent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * How many times each of an agent's tools must actually run before the attempt's reply is accepted.
 * An empty contract asks for nothing.
 */
public record ToolContract(Map<ToolId, Integer> minimums) {

    public ToolContract {
        Map<ToolId, Integer> copy = new LinkedHashMap<>();
        if (minimums != null) {
            for (Map.Entry<ToolId, Integer> entry : minimums.entrySet()) {
                ToolId tool = Objects.requireNonNull(entry.getKey(), "tool");
                Integer count = entry.getValue();
                if (count == null || count < 1) {
                    throw new IllegalArgumentException(
                            "tool '%s' needs a minimum of at least 1".formatted(tool));
                }
                copy.put(tool, count);
            }
        }
        minimums = Collections.unmodifiableMap(copy);
    }

    public static ToolContract none() {
        return new ToolContract(Map.of());
    }

    public boolean isEmpty() {
        return this.minimums.isEmpty();
    }

    /** Fails when a minimum names a tool this agent does not have. */
    public ToolContract checkedAgainst(List<ToolId> tools) {
        List<ToolId> allowed = tools == null ? List.of() : tools;
        List<ToolId> unknown = this.minimums.keySet().stream().filter(tool -> !allowed.contains(tool)).toList();
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException(
                    "tool minimums %s are not tools of this agent; tools are %s".formatted(unknown, allowed));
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
