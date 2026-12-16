package com.davidparry.factory.testsupport;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.model.PromptUsage;

/** Keeps every agent event as a short string, so tests can assert what was counted. */
public class RecordingAgentObserver implements AgentObserver {

    /** What one call on {@code model} read and wrote. */
    public record Tokens(String model, PromptUsage prompt, long completionTokens) {
    }

    private final List<String> violations = new CopyOnWriteArrayList<>();

    private final List<String> corrections = new CopyOnWriteArrayList<>();

    private final List<String> refusals = new CopyOnWriteArrayList<>();

    private final List<String> verified = new CopyOnWriteArrayList<>();

    private final List<Integer> repairs = new CopyOnWriteArrayList<>();

    private final List<String> contexts = new CopyOnWriteArrayList<>();

    private final List<String> routes = new CopyOnWriteArrayList<>();

    private final List<String> costs = new CopyOnWriteArrayList<>();

    private final List<Tokens> tokens = new CopyOnWriteArrayList<>();

    private final List<String> calls = new CopyOnWriteArrayList<>();

    private final List<String> mcpCalls = new CopyOnWriteArrayList<>();

    private final List<String> mcpTimes = new CopyOnWriteArrayList<>();

    @Override
    public <T> T observeCall(AgentId agent, String model, Supplier<T> call) {
        this.calls.add(agent.value() + "/" + model);
        return call.get();
    }

    @Override
    public void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
        this.violations.add(agent.value() + "/" + rule.code());
    }

    @Override
    public void outputCorrected(AgentId agent, String model, ReasonCode rule) {
        this.corrections.add(agent.value() + "/" + model + "/" + rule.code());
    }

    @Override
    public void toolRefused(AgentId agent, String model, String tool, ReasonCode rule) {
        this.refusals.add(agent.value() + "/" + model + "/" + tool + "/" + rule.code());
    }

    @Override
    public void outputVerified(AgentId agent, String model, Object output) {
        this.verified.add(agent.value() + "/" + model + "/" + output);
    }

    @Override
    public void schemaRepaired(AgentId agent, int repairs) {
        this.repairs.add(repairs);
    }

    @Override
    public void contextPlanned(AgentId agent, String model, int tokens, String outcome) {
        this.contexts.add(agent.value() + "/" + outcome);
    }

    @Override
    public void modelRouted(AgentId agent, String model, String outcome) {
        this.routes.add(model + "/" + outcome);
    }

    @Override
    public void modelSpent(AgentId agent, String model, double usd) {
        this.costs.add(model + "/" + usd);
    }

    @Override
    public void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens) {
        this.tokens.add(new Tokens(model, prompt, completionTokens));
    }

    @Override
    public void mcpCalled(AgentId agent, String tool, String outcome) {
        this.mcpCalls.add(agent.value() + "/" + tool + "/" + outcome);
    }

    @Override
    public void mcpTimed(AgentId agent, String tool, String outcome, Duration took) {
        if (took.isNegative()) {
            throw new AssertionError("an MCP call cannot take " + took);
        }
        this.mcpTimes.add(agent.value() + "/" + tool + "/" + outcome);
    }

    /** {@code agent/rule} per violation, in order. */
    public List<String> violations() {
        return List.copyOf(this.violations);
    }

    /** {@code agent/model/rule} per corrected reply, in order. */
    public List<String> corrections() {
        return List.copyOf(this.corrections);
    }

    /** {@code agent/model/tool/rule} per refused tool call, in order. */
    public List<String> refusals() {
        return List.copyOf(this.refusals);
    }

    /** {@code agent/model/output} per output the guard passed and the board took, in order. */
    public List<String> verified() {
        return List.copyOf(this.verified);
    }

    public List<Integer> repairs() {
        return List.copyOf(this.repairs);
    }

    /** {@code agent/outcome} per planned prompt, in order. */
    public List<String> contexts() {
        return List.copyOf(this.contexts);
    }

    /** {@code model/outcome} per routing decision, in order. */
    public List<String> routes() {
        return List.copyOf(this.routes);
    }

    /** {@code model/usd} per call on a model with prices, in order. */
    public List<String> costs() {
        return List.copyOf(this.costs);
    }

    /** The tokens of every call on a model, in order. */
    public List<Tokens> tokens() {
        return List.copyOf(this.tokens);
    }

    /** {@code agent/model} per call sent to a model, in order. */
    public List<String> calls() {
        return List.copyOf(this.calls);
    }

    /** {@code agent/tool/outcome} per MCP tool call, in order. */
    public List<String> mcpCalls() {
        return List.copyOf(this.mcpCalls);
    }

    /** {@code agent/tool/outcome} per timed MCP tool call, in order. */
    public List<String> mcpTimes() {
        return List.copyOf(this.mcpTimes);
    }
}
