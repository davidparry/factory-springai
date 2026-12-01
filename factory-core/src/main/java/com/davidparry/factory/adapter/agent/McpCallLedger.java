package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AttemptReport;

/**
 * What an MCP call is checked and recorded against: the agent running the call, its attempt report
 * and the observer. It rides on the tool context and never reaches MCP {@code _meta}; the attempt
 * report is null when the call is not part of a step.
 */
final class McpCallLedger {

    static final String KEY = "factory.mcp.ledger";

    private final AgentId agent;

    private final AttemptReport report;

    private final AgentObserver observer;

    McpCallLedger(AgentId agent, AttemptReport report, AgentObserver observer) {
        this.agent = Objects.requireNonNull(agent, "agent");
        this.report = report;
        this.observer = Objects.requireNonNull(observer, "observer");
    }

    AgentId agent() {
        return this.agent;
    }

    AttemptReport report() {
        return this.report;
    }

    AgentObserver observer() {
        return this.observer;
    }
}
