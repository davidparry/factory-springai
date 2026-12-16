package com.davidparry.factory.observability;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** What the workflow reports, under the documented names and only the allowed tag keys. */
class MeteredWorkflowObserverTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private final MeteredWorkflowObserver observer = new MeteredWorkflowObserver(this.registry);

    MeteredWorkflowObserverTest() {
        this.registry.config().meterFilter(MetricTagGuard.denyHighCardinality());
    }

    @Test
    void contextBudgetAndTruncationAreGuardrailViolationsOfTheStepAndModel() {
        for (ReasonCode rule : List.of(ReasonCode.CONTEXT_BUDGET, ReasonCode.OUTPUT_TRUNCATED,
                ReasonCode.CONTEXT_TRUNCATED)) {
            this.observer.guardrailViolated(AgentId.READINESS, "qwen3:4b-thinking-2507-q4_K_M", rule);
        }

        assertThat(this.registry.find(AppMeters.GUARDRAIL_VIOLATION).tags("step", "readiness", "model",
                "qwen3:4b-thinking-2507-q4_K_M", "outcome", "refused").counters())
                .extracting(counter -> counter.getId().getTag("rule"))
                .containsExactlyInAnyOrder("context-budget", "output-truncated", "context-truncated");
    }

    @Test
    void aViolationOnACallWithoutAProfiledModelTagsTheModelAsNone() {
        this.observer.guardrailViolated(AgentId.READINESS, null, ReasonCode.SCHEMA);

        assertThat(this.registry.get(AppMeters.GUARDRAIL_VIOLATION).tags("rule", "schema", "model", "none")
                .counter().count()).isEqualTo(1);
    }

    @Test
    void aCorrectedReplyIsAViolationOfItsRuleWithTheCorrectedOutcome() {
        this.observer.outputCorrected(AgentId.READINESS, "qwen3:8b-q4_K_M", ReasonCode.CONTRADICTORY_CRITERIA);

        assertThat(this.registry.get(AppMeters.GUARDRAIL_VIOLATION).tags("rule", "contradictory-criteria", "step",
                "readiness", "model", "qwen3:8b-q4_K_M", "outcome", "corrected").counter().count()).isEqualTo(1);
    }

    @Test
    void eachScreenIsTimedByItsOutcome() {
        this.observer.screened("allowed", Duration.ofMillis(8));
        this.observer.screened("allowed", Duration.ZERO);
        this.observer.screened("harmful-request", Duration.ofSeconds(9));

        assertThat(this.registry.get(AppMeters.SCREEN).tag("outcome", "allowed").timer().count()).isEqualTo(2);
        assertThat(this.registry.get(AppMeters.SCREEN).tag("outcome", "harmful-request").timer()
                .totalTime(TimeUnit.SECONDS)).isEqualTo(9.0);
    }

    @Test
    void workflowAndModelLimitViolationsCarryTheSameTagKeys() {
        new MeteredModelLimitsListener(this.registry).mismatch(ModelRole.DECISION, "qwen3:4b-thinking-2507-q4_K_M",
                true);
        this.observer.guardrailViolated(AgentId.READINESS, "claude-sonnet-5-5", ReasonCode.SCHEMA);
        this.observer.toolRefused(AgentId.READINESS, "claude-sonnet-5-5", "board", ReasonCode.TOOL_MAX);

        assertThat(this.registry.find(AppMeters.GUARDRAIL_VIOLATION).counters()).hasSize(3)
                .extracting(counter -> counter.getId().getTags().stream().map(Tag::getKey).toList())
                .containsOnly(List.of("model", "outcome", "rule", "step", "tool"));
    }

    @Test
    void aRefusedToolCallIsAViolationTaggedWithTheTool() {
        this.observer.toolRefused(AgentId.READINESS, "qwen3:8b-q4_K_M", "searchRequirements", ReasonCode.TOOL_MAX);

        assertThat(this.registry.get(AppMeters.GUARDRAIL_VIOLATION).tags("rule", "tool-max", "step", "readiness",
                "model", "qwen3:8b-q4_K_M", "tool", "searchRequirements", "outcome", "refused").counter().count())
                .isEqualTo(1);
        this.observer.guardrailViolated(AgentId.READINESS, "qwen3:8b-q4_K_M", ReasonCode.SCHEMA);
        assertThat(this.registry.get(AppMeters.GUARDRAIL_VIOLATION).tags("rule", "schema", "tool", "none").counter()
                .count()).as("a rule that does not fire on a tool call has no tool").isEqualTo(1);
    }

    @Test
    void schemaRepairsAreCountedOnlyWhenThereWereAny() {
        this.observer.schemaRepaired(AgentId.READINESS, 0);
        assertThat(this.registry.find(AppMeters.SCHEMA_RETRY).counter()).isNull();

        this.observer.schemaRepaired(AgentId.READINESS, 3);
        assertThat(this.registry.get(AppMeters.SCHEMA_RETRY).tag("step", "readiness").counter().count()).isEqualTo(3);
    }

    @Test
    void contextTokensAreADistributionByStepModelAndOutcome() {
        this.observer.contextPlanned(AgentId.READINESS, "qwen3:4b-thinking-2507-q4_K_M", 1200, "fit");
        this.observer.contextPlanned(AgentId.READINESS, "qwen3:4b-thinking-2507-q4_K_M", 15000, "fallback");

        DistributionSummary fallback = this.registry.get(AppMeters.CONTEXT_TOKENS)
                .tags("step", "readiness", "model", "qwen3:4b-thinking-2507-q4_K_M", "outcome", "fallback")
                .summary();
        assertThat(fallback.count()).isEqualTo(1);
        assertThat(fallback.totalAmount()).isEqualTo(15000);
        assertThat(fallback.getId().getBaseUnit()).isEqualTo("tokens");
    }

    @Test
    void stepAttemptsAndRunStatusesAreCounted() {
        this.observer.stepAttempted(AgentId.READINESS, "transient");
        this.observer.stepAttempted(AgentId.READINESS, "succeeded");
        this.observer.runStatusChanged(RunStatus.RUNNING);
        this.observer.runStatusChanged(RunStatus.COMPLETED);

        assertThat(this.registry.get(AppMeters.STEP_ATTEMPT).tags("step", "readiness", "outcome", "transient")
                .counter().count()).isEqualTo(1);
        assertThat(this.registry.get(AppMeters.RUN_STATUS).tag("status", "completed").counter().count()).isEqualTo(1);
    }

    @Test
    void eachVerifiedVerdictIsCountedByItsStatusAndNoOtherOutputIs() {
        this.observer.outputVerified(AgentId.READINESS, "qwen3:8b", verdict(ReadinessStatus.READY));
        this.observer.outputVerified(AgentId.READINESS, "qwen3:8b", verdict(ReadinessStatus.READY));
        this.observer.outputVerified(AgentId.READINESS, "qwen3:8b", verdict(ReadinessStatus.NEEDS_CLARIFICATION));
        this.observer.outputVerified(AgentId.READINESS, "qwen3:8b", verdict(null));
        this.observer.outputVerified(AgentId.DESIGN_COMPONENTS, "qwen3:8b", "a component draft");

        assertThat(this.registry.get(AppMeters.VERDICT).tag("status", "READY").counter().count()).isEqualTo(2);
        assertThat(this.registry.get(AppMeters.VERDICT).tag("status", "NEEDS_CLARIFICATION").counter().count())
                .isEqualTo(1);
        assertThat(this.registry.get(AppMeters.VERDICT).tag("status", "none").counter().count()).isEqualTo(1);
        assertThat(this.registry.find(AppMeters.VERDICT).counters()).hasSize(3);
    }

    @Test
    void eachClarificationRoundIsCounted() {
        this.observer.clarificationRound();
        this.observer.clarificationRound();

        assertThat(this.registry.get(AppMeters.CLARIFICATION_ROUND).counter().count()).isEqualTo(2);
    }

    private static ReadinessVerdict verdict(ReadinessStatus status) {
        return new ReadinessVerdict(status, 0.8, List.of(), List.of("AC-1"), "judged");
    }

    @Test
    void eachModelsPartInACallIsCountedByStepModelAndOutcome() {
        this.observer.modelRouted(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", "failed-rate-limited");
        this.observer.modelRouted(AgentId.DESIGN_COMPONENTS, "qwen3.6:35b-a3b-coding-mtp-q4_K_M", "served");
        this.observer.modelRouted(AgentId.DESIGN_COMPONENTS, "qwen3.6:35b-a3b-coding-mtp-q4_K_M", "served");

        assertThat(this.registry.get(AppMeters.MODEL_ROUTE)
                .tags("step", "design.components", "model", "qwen3.6:35b-a3b-coding-mtp-q4_K_M", "outcome", "served")
                .counter().count()).isEqualTo(2);
        assertThat(this.registry.get(AppMeters.MODEL_ROUTE).tag("outcome", "failed-rate-limited").counter().count())
                .isEqualTo(1);
    }

    @Test
    void mcpCallsAreCountedByStepToolAndOutcome() {
        this.observer.mcpCalled(AgentId.READINESS, "lookup", "traced");
        this.observer.mcpCalled(AgentId.READINESS, "lookup", "traced");
        this.observer.mcpCalled(AgentId.READINESS, "lookup", "unverified");
        this.observer.mcpCalled(AgentId.DESIGN_COMPONENTS, "lookup", "failed");

        assertThat(this.registry.get(AppMeters.MCP_CALL)
                .tags("step", "readiness", "tool", "lookup", "outcome", "traced").counter().count()).isEqualTo(2);
        assertThat(this.registry.get(AppMeters.MCP_CALL).tags("outcome", "unverified").counter().count()).isEqualTo(1);
        assertThat(this.registry.get(AppMeters.MCP_CALL).tags("step", "design.components", "outcome", "failed")
                .counter().count()).isEqualTo(1);
    }

    @Test
    void aGuardrailThatStoppedTheRunIsCountedUnderTheRunApartFromTheRefusedReplies() {
        this.observer.guardrailViolated(AgentId.DESIGN_TASK_PLAN, "claude-sonnet-5-5", ReasonCode.TRACEABILITY);
        this.observer.guardrailViolated(ReasonCode.TRACEABILITY);

        assertThat(this.registry.get(AppMeters.GUARDRAIL_VIOLATION).tags("rule", "traceability", "step", "run",
                "model", "none", "tool", "none", "outcome", "refused").counter().count()).isEqualTo(1);
        assertThat(this.registry.get(AppMeters.GUARDRAIL_VIOLATION).tags("rule", "traceability", "step",
                "design.task-plan").counter().count()).isEqualTo(1);
    }

    @Test
    void mcpCallsThatReachedTheirServerAreTimedByStepToolAndOutcome() {
        this.observer.mcpTimed(AgentId.READINESS, "repositories_for_client", "traced", Duration.ofMillis(30));
        this.observer.mcpTimed(AgentId.READINESS, "repositories_for_client", "traced", Duration.ofMillis(50));
        this.observer.mcpTimed(AgentId.ARCHITECTURE_SURVEY, "clone_repository", "failed", Duration.ofSeconds(2));

        Timer lookups = this.registry.get(AppMeters.MCP_CALL_DURATION)
                .tags("step", "readiness", "tool", "repositories_for_client", "outcome", "traced").timer();
        assertThat(lookups.count()).isEqualTo(2);
        assertThat(lookups.totalTime(TimeUnit.MILLISECONDS)).isEqualTo(80);
        assertThat(this.registry.get(AppMeters.MCP_CALL_DURATION)
                .tags("step", "architecture.survey", "tool", "clone_repository", "outcome", "failed").timer()
                .max(TimeUnit.SECONDS)).isEqualTo(2);
    }

    @Test
    void eachCallsCostIsAddedUpInDollarsByStepAndModel() {
        this.observer.modelSpent(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", 0.007);
        this.observer.modelSpent(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", 0.003);
        this.observer.modelSpent(AgentId.DESIGN_COMPONENTS, "qwen3.6:35b-a3b-coding-mtp-q4_K_M", 0.0);

        Counter claude = this.registry.get(AppMeters.MODEL_COST)
                .tags("step", "design.components", "model", "claude-sonnet-5-5").counter();
        assertThat(claude.count()).isCloseTo(0.01, within(1e-12));
        assertThat(claude.getId().getBaseUnit()).isEqualTo("usd");
        assertThat(this.registry.get(AppMeters.MODEL_COST).tag("model", "qwen3.6:35b-a3b-coding-mtp-q4_K_M").counter()
                .count()).isZero();
    }

    @Test
    void eachCallsTokensAreAddedUpByTypeSoTheCacheHitRateCanBeRead() {
        this.observer.modelTokens(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", new PromptUsage(1000, 0, 6000, 0),
                400);
        this.observer.modelTokens(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", new PromptUsage(300, 6000, 500, 200),
                350);

        assertThat(tokens("input")).isEqualTo(1300);
        assertThat(tokens("cache_read")).isEqualTo(6000);
        assertThat(tokens("cache_write")).as("both lifetimes").isEqualTo(6700);
        assertThat(tokens("output")).isEqualTo(750);
        assertThat(this.registry.get(AppMeters.MODEL_TOKENS).counters()).allSatisfy(counter -> assertThat(
                counter.getId().getBaseUnit()).isEqualTo("tokens"));
    }

    private double tokens(String type) {
        return this.registry.get(AppMeters.MODEL_TOKENS)
                .tags("step", "design.components", "model", "claude-sonnet-5-5", "type", type).counter().count();
    }

    @Test
    void everyMeterItWritesPassesTheTagGuard() {
        this.observer.guardrailViolated(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", ReasonCode.CONTEXT_BUDGET);
        this.observer.schemaRepaired(AgentId.DESIGN_COMPONENTS, 1);
        this.observer.contextPlanned(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", 900, "selected");
        this.observer.stepAttempted(AgentId.DESIGN_COMPONENTS, "fatal");
        this.observer.runStatusChanged(RunStatus.ESCALATED);
        this.observer.modelRouted(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", "skipped-cooling");
        this.observer.modelSpent(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", 0.25);
        this.observer.modelTokens(AgentId.DESIGN_COMPONENTS, "claude-sonnet-5-5", new PromptUsage(10, 20, 30, 40), 50);
        this.observer.mcpCalled(AgentId.DESIGN_COMPONENTS, "lookup", "traced");
        this.observer.mcpTimed(AgentId.DESIGN_COMPONENTS, "lookup", "traced", Duration.ofMillis(5));
        this.observer.outputVerified(AgentId.READINESS, "claude-sonnet-5-5", verdict(ReadinessStatus.READY));
        this.observer.clarificationRound();

        assertThat(this.registry.getMeters()).hasSize(15).allSatisfy(meter -> assertThat(
                MetricTagGuard.disallowedTagKeys(meter.getId().getName(), Tags.of(meter.getId().getTags())))
                .as(meter.getId().getName()).isEmpty());
        assertThat(this.registry.getMeters()).extracting(Meter::getId).extracting(Meter.Id::getName)
                .as("one token series per type").containsExactlyInAnyOrder(AppMeters.GUARDRAIL_VIOLATION,
                        AppMeters.SCHEMA_RETRY, AppMeters.CONTEXT_TOKENS, AppMeters.STEP_ATTEMPT, AppMeters.RUN_STATUS,
                        AppMeters.MODEL_ROUTE, AppMeters.MODEL_COST, AppMeters.MODEL_TOKENS, AppMeters.MODEL_TOKENS,
                        AppMeters.MODEL_TOKENS, AppMeters.MODEL_TOKENS, AppMeters.MCP_CALL,
                        AppMeters.MCP_CALL_DURATION, AppMeters.VERDICT, AppMeters.CLARIFICATION_ROUND);
    }
}
