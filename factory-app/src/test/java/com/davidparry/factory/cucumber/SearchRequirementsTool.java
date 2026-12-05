package com.davidparry.factory.cucumber;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import com.davidparry.factory.domain.agent.ToolId;

/**
 * A pack tool the per-tool cap scenario lets a step call a fixed number of times. Every search
 * finds the same criterion, and each search that reaches the tool is counted.
 */
final class SearchRequirementsTool {

    static final ToolId ID = new ToolId("searchRequirements");

    private final AtomicInteger calls = new AtomicInteger();

    @Tool(name = "searchRequirements", description = "Searches the requirements for a phrase")
    public String searchRequirements(@ToolParam(description = "The phrase to look for") String phrase) {
        this.calls.incrementAndGet();
        return "AC-1: the charge is in EUR.";
    }

    int calls() {
        return this.calls.get();
    }
}
