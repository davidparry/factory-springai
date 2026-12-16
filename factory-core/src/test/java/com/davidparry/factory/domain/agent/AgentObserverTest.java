package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.model.PromptUsage;

import static org.assertj.core.api.Assertions.assertThat;

class AgentObserverTest {

    private static final AgentId PROBE = new AgentId("probe");

    private final List<String> heard = new ArrayList<>();

    @Test
    void theFirstObserverWrapsTheRestAroundACall() {
        AgentObserver all = AgentObserver.all(List.of(recording("outer"), recording("inner")));

        String reply = all.observeCall(PROBE, "model-a", () -> {
            this.heard.add("call");
            return "reply";
        });

        assertThat(reply).isEqualTo("reply");
        assertThat(this.heard).containsExactly("outer call model-a", "inner call model-a", "call", "inner call ended",
                "outer call ended");
    }

    @Test
    void everyObserverHearsEveryEvent() {
        AgentObserver all = AgentObserver.all(List.of(recording("first"), recording("second")));

        all.guardrailViolated(PROBE, "model-a", ReasonCode.SCHEMA);
        all.outputCorrected(PROBE, "model-a", ReasonCode.READY_WITHOUT_CITATION);
        all.toolRefused(PROBE, "model-a", "board", ReasonCode.TOOL_MAX);
        all.outputVerified(PROBE, "model-a", "pong");
        all.schemaRepaired(PROBE, 2);
        all.contextPlanned(PROBE, "model-a", 120, "fit");
        all.modelRouted(PROBE, "model-a", "served");
        all.modelSpent(PROBE, "model-a", 0.25);
        all.modelTokens(PROBE, "model-a", new PromptUsage(1, 2, 3, 4), 5);
        all.mcpCalled(PROBE, "lookup", "traced");
        all.mcpTimed(PROBE, "lookup", "traced", Duration.ofMillis(40));

        assertThat(this.heard).containsExactly(
                "first guardrail schema", "second guardrail schema",
                "first corrected ready-without-citation", "second corrected ready-without-citation",
                "first refused board tool-max", "second refused board tool-max",
                "first verified pong", "second verified pong",
                "first repaired 2", "second repaired 2",
                "first planned 120 fit", "second planned 120 fit",
                "first routed served", "second routed served",
                "first spent 0.25", "second spent 0.25",
                "first tokens 10 5", "second tokens 10 5",
                "first mcp lookup traced", "second mcp lookup traced",
                "first timed lookup traced PT0.04S", "second timed lookup traced PT0.04S");
    }

    @Test
    void withoutObserversTheCallStillRuns() {
        assertThat(AgentObserver.all(List.of()).observeCall(PROBE, null, () -> "reply")).isEqualTo("reply");
    }

    @Test
    void anObserverIgnoresTheHooksItDoesNotOverride() {
        AgentObserver bare = new AgentObserver() {
        };

        bare.guardrailViolated(PROBE, "model-a", ReasonCode.SCHEMA);
        bare.outputCorrected(PROBE, "model-a", ReasonCode.READY_WITHOUT_CITATION);
        bare.toolRefused(PROBE, "model-a", "board", ReasonCode.TOOL_MAX);
        bare.outputVerified(PROBE, "model-a", "pong");
        bare.schemaRepaired(PROBE, 2);
        bare.contextPlanned(PROBE, "model-a", 120, "fit");
        bare.modelRouted(PROBE, "model-a", "served");
        bare.modelSpent(PROBE, "model-a", 0.25);
        bare.modelTokens(PROBE, "model-a", new PromptUsage(1, 2, 3, 4), 5);
        bare.mcpCalled(PROBE, "lookup", "traced");
        bare.mcpTimed(PROBE, "lookup", "traced", Duration.ofMillis(40));

        assertThat(bare.observeCall(PROBE, "model-a", () -> "reply")).isEqualTo("reply");
    }

    private AgentObserver recording(String name) {
        return new AgentObserver() {
            @Override
            public <T> T observeCall(AgentId agent, String model, Supplier<T> call) {
                AgentObserverTest.this.heard.add(name + " call " + model);
                T result = call.get();
                AgentObserverTest.this.heard.add(name + " call ended");
                return result;
            }

            @Override
            public void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
                AgentObserverTest.this.heard.add(name + " guardrail " + rule.code());
            }

            @Override
            public void outputCorrected(AgentId agent, String model, ReasonCode rule) {
                AgentObserverTest.this.heard.add(name + " corrected " + rule.code());
            }

            @Override
            public void toolRefused(AgentId agent, String model, String tool, ReasonCode rule) {
                AgentObserverTest.this.heard.add(name + " refused " + tool + " " + rule.code());
            }

            @Override
            public void outputVerified(AgentId agent, String model, Object output) {
                AgentObserverTest.this.heard.add(name + " verified " + output);
            }

            @Override
            public void schemaRepaired(AgentId agent, int repairs) {
                AgentObserverTest.this.heard.add(name + " repaired " + repairs);
            }

            @Override
            public void contextPlanned(AgentId agent, String model, int tokens, String outcome) {
                AgentObserverTest.this.heard.add(name + " planned " + tokens + " " + outcome);
            }

            @Override
            public void modelRouted(AgentId agent, String model, String outcome) {
                AgentObserverTest.this.heard.add(name + " routed " + outcome);
            }

            @Override
            public void modelSpent(AgentId agent, String model, double usd) {
                AgentObserverTest.this.heard.add(name + " spent " + usd);
            }

            @Override
            public void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens) {
                AgentObserverTest.this.heard.add(name + " tokens " + prompt.total() + " " + completionTokens);
            }

            @Override
            public void mcpCalled(AgentId agent, String tool, String outcome) {
                AgentObserverTest.this.heard.add(name + " mcp " + tool + " " + outcome);
            }

            @Override
            public void mcpTimed(AgentId agent, String tool, String outcome, Duration took) {
                AgentObserverTest.this.heard.add(name + " timed " + tool + " " + outcome + " " + took);
            }
        };
    }
}
