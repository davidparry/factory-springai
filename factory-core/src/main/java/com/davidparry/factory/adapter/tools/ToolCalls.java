package com.davidparry.factory.adapter.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import com.davidparry.factory.adapter.pass.StepFailedException;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;

/**
 * How many times each tool ran during one try of a step. A tool past its cap stops the try, and once
 * the model has answered, a pack tool that ran fewer times than its pack requires fails the try.
 */
public final class ToolCalls {

    private final int cap;

    private final Map<String, Integer> counts = new ConcurrentHashMap<>();

    public ToolCalls(int cap) {
        if (cap < 1) {
            throw new IllegalArgumentException("A tool's call cap must be at least 1, not " + cap);
        }
        this.cap = cap;
    }

    /** Counts one call of {@code tool}, refusing it when the tool has used up its cap. */
    void record(String tool) {
        int calls = this.counts.merge(tool, 1, Integer::sum);
        if (calls > this.cap) {
            throw new StepFailedException(new StepFailure.Semantic(ReasonCode.TOOL_LIMIT,
                    "the model called %s more than %d times".formatted(tool, this.cap)));
        }
    }

    /** How many times {@code tool} ran. */
    public int count(String tool) {
        return this.counts.getOrDefault(tool, 0);
    }

    /** The tool-minimum failure when a tool in {@code minimums} ran fewer times than it requires. */
    public Optional<StepFailure> shortfall(Map<String, Integer> minimums) {
        List<String> missing = new ArrayList<>();
        new TreeMap<>(minimums).forEach((tool, minimum) -> {
            int ran = count(tool);
            if (ran < minimum) {
                missing.add("%s ran %d of %d times".formatted(tool, ran, minimum));
            }
        });
        return missing.isEmpty() ? Optional.empty()
                : Optional.of(new StepFailure.Semantic(ReasonCode.TOOL_MINIMUM, String.join(", ", missing)));
    }
}
