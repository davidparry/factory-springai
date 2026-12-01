package com.davidparry.factory.domain.agent;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * The memory a selector chose when eligible memory overflowed the budget.
 *
 * <p>A selection is only used if every id names a candidate it was offered, no id repeats, it fits
 * the room that was left, and the selector is more than {@link #MIN_CONFIDENCE} sure; anything else
 * falls back to the deterministic fill.
 */
public record ContextSelection(List<String> ids, double confidence, String reason) {

    /** The confidence a selection must exceed to be used: Embabel's ranker cut-off. */
    public static final double MIN_CONFIDENCE = 0.6;

    public ContextSelection {
        ids = ids == null ? List.of() : List.copyOf(ids);
        reason = reason == null ? "" : reason;
    }

    /** Whether this selection may be used for these candidates and this much room. */
    public boolean acceptableFor(Map<String, ContextCandidate> offered, int room) {
        if (!(this.confidence > MIN_CONFIDENCE) || new HashSet<>(this.ids).size() != this.ids.size()) {
            return false;
        }
        if (!offered.keySet().containsAll(this.ids)) {
            return false;
        }
        return ContextPlanner.cost(this.ids.stream().map(offered::get).toList()) <= room;
    }
}
