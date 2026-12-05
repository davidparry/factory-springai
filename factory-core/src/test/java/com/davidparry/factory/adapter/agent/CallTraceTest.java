package com.davidparry.factory.adapter.agent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.CostGuard;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.ProviderSupport;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** What one attempt counts of its calls when the provider read part of the prompt from its cache. */
class CallTraceTest {

    private static final ProviderSupport ANTHROPIC = OfflineProviders.of(ModelProvider.ANTHROPIC);

    private static final AgentId PROBE = new AgentId("probe");

    private final CalibratedTokenEstimator estimator = new CalibratedTokenEstimator(String::length, 1.0);

    private final CallTrace trace = new CallTrace(PROBE, "claude-sonnet-5-5", this.estimator, 100_000,
            RunBudget.unlimited(), CostGuard.none(), ContextSettings.defaults(), AgentObserver.none());

    @Test
    void everyPromptTokenCountsWhetherItWasReadFreshFromTheCacheOrWrittenToIt() {
        this.trace.afterCall(1000, reply(new DefaultUsage(100, 40, 140, null, 850L, 50L)), ANTHROPIC);
        this.trace.afterCall(1000, reply(new DefaultUsage(20, 10, 30, null, 950L, 0L)), ANTHROPIC);

        assertThat(this.trace.prompt()).isEqualTo(new PromptUsage(120, 1800, 50, 0));
        assertThat(this.trace.promptTokens()).isEqualTo(1970);
        assertThat(this.trace.spent()).as("what the run budget is charged").isEqualTo(2020);
        assertThat(this.trace.costMicros()).as("no prices without a model's guard").isZero();
    }

    @Test
    void calibrationComparesTheWholePromptWithTheEstimate() {
        for (int call = 0; call < 3; call++) {
            this.trace.afterCall(1000, reply(new DefaultUsage(100, 40, 140, null, 1100L, 0L)), ANTHROPIC);
        }

        assertThat(this.estimator.multiplier()).as("1200 read for 1000 estimated, with the margin on top")
                .isCloseTo(1.2 * 1.05, within(1e-9));
    }

    @Test
    void eachRequestIsCostedAndOneThatCouldTakeTheCallOverItsLimitIsRefused() {
        ResolvedModel sonnet = new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, "claude-sonnet-5-5-priced",
                ModelProfile.builder("claude-sonnet-5-5-priced").contextWindow(262_144).maxOutputTokens(32_768)
                        .prices(2.0, 10.0).build(),
                1024, null, null);
        MutableClock clock = new MutableClock(Instant.parse("2026-10-30T12:00:00Z"));
        ModelRouter router = new ModelRouter(new ModelHealth(clock), new InMemoryTokenLedger(),
                new ModelRouter.Budgets(Map.of(), Map.of(), Map.of(PROBE.value(),
                        Map.of(sonnet.model(), new AgentCostBudget(new BigDecimal("0.05"), null, null, null)))),
                RoutingSettings.defaults(), Map.of(), ModelGate.open(), OfflineProviders.classifier(), clock);
        RecordingAgentObserver observer = new RecordingAgentObserver();
        CallTrace guarded = new CallTrace(PROBE, sonnet.model(), this.estimator, 100_000, RunBudget.unlimited(),
                router.costGuard(PROBE, sonnet), ContextSettings.defaults(), observer);

        guarded.beforeCall(1000);
        guarded.afterCall(1000, reply(new DefaultUsage(1000, 3000, 4000)), ANTHROPIC);

        assertThat(guarded.costMicros()).as("1000 x $2 + 3000 x $10 per million").isEqualTo(32_000);
        assertThatCode(() -> guarded.beforeCall(3800)).as("$0.032 + 3800 x $2 + 1024 x $10 per million fits $0.05")
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> guarded.beforeCall(4000)).isInstanceOfSatisfying(StepFailureException.class, ex -> {
            assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
            assertThat(ex.failure().reason()).isEqualTo("cost-budget");
            assertThat(ex.failure().detail()).isEqualTo("probe may spend $0.05 per call on 'claude-sonnet-5-5-priced'; "
                    + "this call has spent $0.032 and its next request may cost $0.01824");
        });
        assertThat(observer.violations()).containsExactly("probe/cost-budget");
    }

    @Test
    void aRequestOverThePromptCeilingIsRefusedAsAContextBudgetViolation() {
        RecordingAgentObserver observer = new RecordingAgentObserver();
        CallTrace tight = new CallTrace(PROBE, "claude-sonnet-5-5", this.estimator, 1000, RunBudget.unlimited(),
                CostGuard.none(), ContextSettings.defaults(), observer);

        assertThatThrownBy(() -> tight.beforeCall(1001)).isInstanceOfSatisfying(StepFailureException.class, ex -> {
            assertThat(ex.failure().reason()).isEqualTo("context-budget");
            assertThat(ex.failure().detail())
                    .isEqualTo("the request holds about 1001 tokens; calls on 'claude-sonnet-5-5' may use 1000");
        });
        assertThat(observer.violations()).containsExactly("probe/context-budget");
    }

    @Test
    void aReplyWithoutUsageRateLimitsOrAGenerationCountsOnlyAsACall() {
        ChatResponse bare = new ChatResponse(List.of(), ChatResponseMetadata.builder().usage(null).rateLimit(null)
                .build());

        this.trace.afterCall(5000, null, ANTHROPIC);
        this.trace.afterCall(5000, bare, OfflineProviders.of(ModelProvider.OLLAMA));

        assertThat(this.trace.modelCalls()).isEqualTo(2);
        assertThat(this.trace.spent()).isZero();
        assertThat(this.trace.rateLimit()).isNull();
    }

    @Test
    void anOllamaReplyThatReadTheWholePromptPasses() {
        this.trace.afterCall(5000, reply(new DefaultUsage(4800, 20)), OfflineProviders.of(ModelProvider.OLLAMA));

        assertThat(this.trace.promptTokens()).isEqualTo(4800);
    }

    @Test
    void aUsageWithoutACompletionCountChargesOnlyItsPrompt() {
        Usage promptOnly = new Usage() {
            @Override
            public Integer getPromptTokens() {
                return 100;
            }

            @Override
            public Integer getCompletionTokens() {
                return null;
            }

            @Override
            public Object getNativeUsage() {
                return null;
            }
        };

        this.trace.afterCall(100, new ChatResponse(List.of(new Generation(AssistantMessage.builder().content("{}")
                .build())), ChatResponseMetadata.builder().usage(promptOnly).build()), ANTHROPIC);

        assertThat(this.trace.promptTokens()).isEqualTo(100);
        assertThat(this.trace.completionTokens()).isZero();
    }

    private static ChatResponse reply(DefaultUsage usage) {
        return new ChatResponse(List.of(new Generation(AssistantMessage.builder().content("{}").build())),
                ChatResponseMetadata.builder().usage(usage).build());
    }
}
