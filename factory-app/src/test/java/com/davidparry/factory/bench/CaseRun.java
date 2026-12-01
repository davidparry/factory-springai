package com.davidparry.factory.bench;

import java.time.Duration;
import java.util.List;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

import com.davidparry.factory.domain.agent.StepFailure;

/**
 * What one run of one case produced: the output as JSON, or the failure the step ended with; every
 * model call and tool call it made, the synthetic MCP server's calls, and the system prompt the
 * agent under test was given.
 *
 * @param failure the step's failure, or {@code null} when it returned an output
 * @param error anything else that ended the run, such as an exception from the runner, or {@code null}
 * @param calls the model calls, nested agents' included, in order
 * @param systemPrompt the system prompt the agent under test ran with
 */
public record CaseRun(AgentCase source, String agent, JsonNode output, StepFailure failure, String error,
        List<ModelCall> calls, List<ToolCall> tools, List<SyntheticMcpServer.Call> mcpCalls, String systemPrompt,
        Duration elapsed) {

    public CaseRun {
        output = output == null ? MissingNode.getInstance() : output;
        calls = List.copyOf(calls);
        tools = List.copyOf(tools);
        mcpCalls = List.copyOf(mcpCalls);
        systemPrompt = systemPrompt == null ? "" : systemPrompt;
    }

    public boolean succeeded() {
        return this.failure == null && this.error == null;
    }

    /** The reason code the step failed with, or {@code null}. */
    public String reason() {
        return this.failure == null ? null : this.failure.reason();
    }

    /** The agent under test's own model calls. */
    public List<ModelCall> ownCalls() {
        return this.calls.stream().filter(call -> this.agent.equals(call.agent())).toList();
    }

    /** The first prompt the agent under test was given, or empty text when it was never called. */
    public String firstPrompt() {
        List<ModelCall> own = ownCalls();
        return own.isEmpty() ? "" : own.getFirst().prompt();
    }

    /** The replies the agent under test gave after the first that were neither tool calls nor its first answer. */
    public int repairs() {
        long answers = ownCalls().stream().filter(call -> !call.toolCall()).count();
        return (int) Math.max(0, answers - 1);
    }

    /** One model call: whose it was, on which model, the prompt it was given and the reply. */
    public record ModelCall(String agent, String model, String prompt, String reply) {

        public boolean toolCall() {
            return this.reply.contains("tool-call ");
        }
    }

    /** One tool call: whose it was, the tool's name and the arguments. */
    public record ToolCall(String agent, String name, String input) {
    }
}
