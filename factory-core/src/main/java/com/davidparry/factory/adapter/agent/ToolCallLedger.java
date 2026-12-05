package com.davidparry.factory.adapter.agent;

import java.util.LinkedHashMap;
import java.util.Map;

import com.davidparry.factory.domain.agent.ToolId;

/**
 * How many times each pack tool ran during one attempt. The same instance is placed on the advisor
 * context and the tool context, so the contract sees the calls the tools recorded.
 */
final class ToolCallLedger {

    static final String KEY = "factory.tool-calls";

    private final Map<ToolId, Integer> counts = new LinkedHashMap<>();

    void record(ToolId tool) {
        this.counts.merge(tool, 1, Integer::sum);
    }

    Map<ToolId, Integer> counts() {
        return Map.copyOf(this.counts);
    }

    int count(ToolId tool) {
        return this.counts.getOrDefault(tool, 0);
    }
}
