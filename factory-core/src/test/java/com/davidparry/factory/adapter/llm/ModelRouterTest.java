package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.errors.UnexpectedStatusCodeException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.metadata.EmptyRateLimit;
import org.springframework.ai.chat.metadata.RateLimit;
import org.springframework.ai.retry.NonTransientAiException;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptCache;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.OfflineProviders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelRouterTest {

    private static final AgentId AGENT = AgentId.DESIGN_COMPONENTS;

    private static final AgentId OTHER = AgentId.DESIGN_RISKS;

    private static final ResolvedModel CLAUDE = ModelHealthTest.model(ModelProvider.ANTHROPIC, "claude-sonnet-5-5");

    private static final ResolvedModel HAIKU = ModelHealthTest.model(ModelProvider.ANTHROPIC, "claude-haiku-5");

    private static final ResolvedModel CODER =
            ModelHealthTest.model(ModelProvider.OLLAMA, "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private static final ResolvedModel JUDGE =
            ModelHealthTest.model(ModelProvider.OLLAMA, "qwen3:4b-thinking-2507-q4_K_M");

    private static final ResolvedModel SONNET = priced(ModelProvider.ANTHROPIC, "claude-sonnet-5-5-priced", 2.0, 10.0);

    private static final ResolvedModel MINI = priced(ModelProvider.OPENAI, "gpt-5-mini-2025-08-07", 0.25, 2.0);

    private static final ResolvedModel UNPRICED = priced(ModelProvider.OLLAMA, "mystery:7b", null, null);

    private static final ResolvedModel TINY = priced(ModelProvider.OLLAMA, "tiny:1b", 0.0, 0.0);

    private static final JsonValue BODY = JsonValue.from(Map.of("error", Map.of("message", "secret requirement text")));

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-30T12:00:00Z"));

    private final ModelRouter router = router(ModelGate.open());

    /**
     * An overloaded provider cools its model: {@link ModelRouter} falls back, tries that model after the
     * others, though still as a last resort, and restores the order once the cooldown ends.
     */
    @Test
    void aModelThatWentDownMovesToTheBackUntilItsCooldownEnds() {
        assertThat(order(this.router, CLAUDE, CODER)).containsExactly(CLAUDE, CODER);

        StepFailure overloaded = this.router.failed(CLAUDE, overloaded());

        assertThat(overloaded).isInstanceOf(StepFailure.Transient.class);
        assertThat(ModelRouter.fallsBack(overloaded)).isTrue();
        assertThat(order(this.router, CLAUDE, CODER)).containsExactly(CODER, CLAUDE);
        assertThat(this.router.coolingReason(CLAUDE)).contains("provider-unavailable");
        assertThat(this.router.unusable(CLAUDE)).as("still a last resort").isEmpty();

        this.clock.advance(Duration.ofSeconds(61));

        assertThat(order(this.router, CLAUDE, CODER)).containsExactly(CLAUDE, CODER);
    }

    /**
     * A {@link RoutingStrategy#CHEAPEST} category orders its models by each {@link CallEstimate}'s cost at
     * the profile's prices: free models keep their order, priced ones follow by cost, then unpriced ones,
     * and a model the request does not fit goes last. Another category keeps its order.
     */
    @Test
    void aCheapestCategoryTriesTheLowestEstimatedCostFirst() {
        ModelRouter router = router(ModelRouter.Budgets.none(), RoutingSettings.defaults(),
                Map.of(ModelRole.DESIGN, RoutingStrategy.CHEAPEST));
        CallEstimate sonnet = fitting(SONNET);
        CallEstimate mini = fitting(MINI);
        CallEstimate coder = fitting(CODER);
        CallEstimate judge = fitting(JUDGE);
        CallEstimate unpriced = fitting(UNPRICED);
        CallEstimate tooSmall = new CallEstimate(TINY, 10_000, 1024, 8192, false);

        assertThat(sonnet.costMicros()).as("10000 x $2 + 1024 x $10 per million").isEqualTo(30_240);
        assertThat(mini.costMicros()).isEqualTo(4548);
        assertThat(router.order(ModelRole.DESIGN, List.of(unpriced, sonnet, tooSmall, mini, coder, judge)))
                .as("the free ones keep their order; unpriced, then what cannot fit, go last")
                .containsExactly(coder, judge, mini, sonnet, unpriced, tooSmall);
        assertThat(router.order(ModelRole.DECISION, List.of(sonnet, mini))).as("another category keeps its order")
                .containsExactly(sonnet, mini);
    }

    @Test
    void aBestFitCategoryTriesTheSmallestWindowThatHoldsTheRequest() {
        ModelRouter router = router(ModelRouter.Budgets.none(), RoutingSettings.defaults(),
                Map.of(ModelRole.DESIGN, RoutingStrategy.BEST_FIT));
        CallEstimate claude = new CallEstimate(CLAUDE, 3000, 1024, 200_000, true);
        CallEstimate coder = new CallEstimate(CODER, 3000, 1024, 16_384, true);
        CallEstimate judge = new CallEstimate(JUDGE, 3000, 1024, 16_384, true);
        CallEstimate claudeForMore = new CallEstimate(CLAUDE, 40_000, 1024, 200_000, true);
        CallEstimate coderForMore = new CallEstimate(CODER, 40_000, 1024, 16_384, false);

        assertThat(router.order(ModelRole.DESIGN, List.of(claude, coder))).containsExactly(coder, claude);
        assertThat(router.order(ModelRole.DESIGN, List.of(coderForMore, claudeForMore)))
                .as("a request the small window cannot hold moves up").containsExactly(claudeForMore, coderForMore);
        assertThat(router.order(ModelRole.DESIGN, List.of(judge, claude, coder))).as("equal windows keep their order")
                .containsExactly(judge, coder, claude);
        CallEstimate claudeForTooMuch = new CallEstimate(CLAUDE, 400_000, 1024, 200_000, false);
        assertThat(router.order(ModelRole.DESIGN, List.of(claudeForTooMuch, coderForMore)))
                .as("models the request fits none of keep their order").containsExactly(claudeForTooMuch, coderForMore);
    }

    @Test
    void withBudgetAwareRoutingAModelNearItsBudgetYieldsButStaysAheadOfACoolingOne() {
        ModelRouter router = router(new ModelRouter.Budgets(Map.of(CLAUDE.model(), new TokenBudget(null, 10_000L, null)),
                Map.of()), new RoutingSettings(null, null, null, true, 0.8), Map.of());

        router.spent(AGENT, CLAUDE, PromptUsage.uncached(6000), 1000);
        assertThat(router.nearBudget(CLAUDE)).as("70% spent").isFalse();
        assertThat(order(router, CLAUDE, CODER, JUDGE)).containsExactly(CLAUDE, CODER, JUDGE);

        router.spent(AGENT, CLAUDE, PromptUsage.uncached(1000), 0);
        router.failed(JUDGE, overloaded());

        assertThat(router.nearBudget(CLAUDE)).as("80% spent").isTrue();
        assertThat(order(router, CLAUDE, CODER, JUDGE)).containsExactly(CODER, CLAUDE, JUDGE);
        assertThat(router.overBudget(AGENT, CLAUDE, 1000, 1000)).as("the rest is still there when nothing else answers")
                .isFalse();

        this.clock.advance(Duration.ofDays(1).plusSeconds(1));
        assertThat(router.nearBudget(CLAUDE)).isFalse();
    }

    @Test
    void withoutBudgetAwareRoutingAModelKeepsItsPlaceUntilItsBudgetIsSpent() {
        ModelRouter router = router(new ModelRouter.Budgets(Map.of(CLAUDE.model(), new TokenBudget(null, 10_000L, null)),
                Map.of()), RoutingSettings.defaults(), Map.of());

        router.spent(AGENT, CLAUDE, PromptUsage.uncached(9000), 500);

        assertThat(router.nearBudget(CLAUDE)).isFalse();
        assertThat(order(router, CLAUDE, CODER)).containsExactly(CLAUDE, CODER);
        assertThat(router.overBudget(AGENT, CLAUDE, 400, 200)).isTrue();
    }

    @Test
    void theCostBudgetCountsDollarsAtTheModelsPricesOverTheDayAndTheMonth() {
        ModelRouter router = router(new ModelRouter.Budgets(Map.of(), Map.of(SONNET.model(),
                new CostBudget(null, new BigDecimal("1"), new BigDecimal("2")))), RoutingSettings.defaults(), Map.of());

        assertThat(router.spent(AGENT, SONNET, PromptUsage.uncached(100_000), 50_000)).as("$0.20 + $0.50, in micro-dollars")
                .isEqualTo(700_000);
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 50_000)).isTrue();
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 10_000)).as("$0.70 + $0.30 is exactly the day's dollar")
                .isFalse();
        assertThat(router.overBudget(AGENT, CODER, 1_000_000, 1_000_000)).as("no cost budget configured").isFalse();

        this.clock.advance(Duration.ofDays(1).plusSeconds(1));
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 50_000)).as("a new day").isFalse();

        router.spent(AGENT, SONNET, PromptUsage.uncached(100_000), 50_000);
        this.clock.advance(Duration.ofDays(1).plusSeconds(1));
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 50_000)).as("$1.40 of the month's $2 spent").isTrue();
    }

    /**
     * An {@link AgentCostBudget} counts only that agent's calls on that model: another agent's spend there
     * does not count against it, neither another agent nor the agent on another model is limited by it, and
     * a day later the spend has left its window.
     */
    @Test
    void anAgentsCostBudgetCountsOnlyItsOwnCallsOnThatModel() {
        ModelRouter router = router(agentBudget(new AgentCostBudget(null, null, new BigDecimal("1"), null)),
                RoutingSettings.defaults(), Map.of());

        router.spent(AGENT, SONNET, PromptUsage.uncached(100_000), 50_000);
        router.spent(OTHER, SONNET, PromptUsage.uncached(100_000), 50_000);

        assertThat(router.overBudget(AGENT, SONNET, 100_000, 10_000)).as("$0.70 + $0.30 is exactly the agent's dollar")
                .isFalse();
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 10_001)).isTrue();
        assertThat(router.overBudget(OTHER, SONNET, 1_000_000, 0)).as("another agent has no budget").isFalse();
        assertThat(router.overBudget(AGENT, MINI, 1_000_000, 0)).as("nor the agent on another model").isFalse();

        this.clock.advance(Duration.ofDays(1).plusSeconds(1));
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 50_000)).as("a new day").isFalse();
    }

    @Test
    void anAgentsPerCallLimitSkipsAModelWhoseFirstRequestMayCostMore() {
        ModelRouter router = router(agentBudget(new AgentCostBudget(new BigDecimal("0.30"), null, null, null)),
                RoutingSettings.defaults(), Map.of());

        assertThat(router.overBudget(AGENT, SONNET, 100_000, 10_000)).as("exactly $0.30").isFalse();
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 10_001)).isTrue();

        router.spent(AGENT, SONNET, PromptUsage.uncached(1_000_000), 1_000_000);
        assertThat(router.overBudget(AGENT, SONNET, 100_000, 10_000)).as("each call has its own limit").isFalse();
    }

    /**
     * A {@link CostGuard} refuses the next request when this call's spend plus what that request may cost
     * would pass the agent's per-call limit, or, with what the ledger already holds, the agent's or the
     * model's daily limit. It reads the ledger at each check, and a call with no limits set is never refused.
     */
    @Test
    void theCostGuardAddsTheCallsSpendToTheWindowsOfTheModelAndOfTheAgent() {
        ModelRouter router = router(new ModelRouter.Budgets(Map.of(),
                Map.of(SONNET.model(), new CostBudget(null, new BigDecimal("2"), null)),
                Map.of(AGENT.value(), Map.of(SONNET.model(),
                        new AgentCostBudget(new BigDecimal("0.50"), null, new BigDecimal("1"), null)))),
                RoutingSettings.defaults(), Map.of());
        CostGuard guard = router.costGuard(AGENT, SONNET);

        assertThat(guard.refusal(469_760, 10_000)).as("$0.46976 + 10000 x $2 + 1024 x $10 per million is $0.50")
                .isEmpty();
        assertThat(guard.refusal(469_761, 10_000)).contains("design.components may spend $0.50 per call on "
                + "'claude-sonnet-5-5-priced'; this call has spent $0.469761 and its next request may cost $0.03024");

        router.spent(AGENT, SONNET, PromptUsage.uncached(100_000), 50_000);
        assertThat(guard.refusal(269_760, 10_000)).as("read from the ledger at each check").isEmpty();
        assertThat(guard.refusal(269_761, 10_000)).contains("design.components on 'claude-sonnet-5-5-priced' may "
                + "spend $1.00 per day; $0.969761 is spent and the next request may cost $0.03024");

        router.spent(OTHER, SONNET, PromptUsage.uncached(500_000), 0);
        assertThat(router.costGuard(OTHER, SONNET).refusal(269_761, 10_000)).contains("'claude-sonnet-5-5-priced' "
                + "may spend $2.00 per day; $1.969761 is spent and the next request may cost $0.03024");
        assertThat(router.costGuard(OTHER, CODER).refusal(1_000_000_000L, 1_000_000)).as("no limits, no prices")
                .isEmpty();
    }

    @Test
    void aCallACostBudgetStoppedMovesOnWithoutCoolingTheModel() {
        StepFailure stopped = this.router.failed(CLAUDE,
                new StepFailureException(new StepFailure.Fatal(ReasonCode.COST_BUDGET, "the call spent its limit")));

        assertThat(ModelRouter.fallsBack(stopped)).isTrue();
        assertThat(this.router.coolingReason(CLAUDE)).isEmpty();
        assertThat(order(this.router, CLAUDE, CODER)).containsExactly(CLAUDE, CODER);
    }

    @Test
    void anAgentCostBudgetNamesAKnownAgentAModelItRunsOnAndALimitOneRequestFits() {
        ModelRouter router = router(agentBudget(new AgentCostBudget(new BigDecimal("0.03"), null, null, null)),
                RoutingSettings.defaults(), Map.of());

        assertThatThrownBy(() -> router.requireKnownAgents(List.of(OTHER))).isInstanceOf(IllegalStateException.class)
                .hasMessage("factory.models.agent-cost-budgets names [design.components], but no agent pack has that "
                        + "id; agents are [design.risks]");
        router.requireKnownAgents(List.of(AGENT, OTHER));

        assertThatThrownBy(() -> router.requireRunsOn(AGENT, List.of(MINI, CODER)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("factory.models.agent-cost-budgets.[design.components] names [claude-sonnet-5-5-priced], "
                        + "but the agent runs only on [gpt-5-mini-2025-08-07, qwen3.6:35b-a3b-coding-mtp-q4_K_M]");
        router.requireRunsOn(AGENT, List.of(SONNET, CODER));
        router.requireRunsOn(OTHER, List.of(CODER));

        assertThatThrownBy(() -> router.requireAffordable(AGENT, SONNET, 10_000))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("factory.models.agent-cost-budgets.[design.components].[claude-sonnet-5-5-priced].per-call "
                        + "is $0.03, but one request may cost $0.03024: the agent's fixed prompt of about 10000 tokens "
                        + "and a reply of up to 1024");
        router.requireAffordable(AGENT, SONNET, 1000);
        router.requireAffordable(OTHER, SONNET, 10_000);
    }

    @Test
    void aModelThatCachesIsBudgetedAsIfItWroteItsWholePrompt() {
        ResolvedModel fresh = cachePriced(PromptCache.OFF, null);
        ResolvedModel cached = cachePriced(PromptCache.CONVERSATION, null);
        ResolvedModel hourly = cachePriced(PromptCache.SYSTEM, ResolvedModel.HOUR);
        ModelRouter router = router(new ModelRouter.Budgets(Map.of(), Map.of(cached.model(),
                new CostBudget(null, new BigDecimal("1"), null))), RoutingSettings.defaults(), Map.of());

        assertThat(fitting(fresh).costMicros()).as("10000 x $2 + 1024 x $10 per million").isEqualTo(30_240);
        assertThat(fitting(cached).costMicros()).as("10000 x $2.50 + 1024 x $10 per million").isEqualTo(35_240);
        assertThat(fitting(hourly).costMicros()).as("10000 x $4 + 1024 x $10 per million").isEqualTo(50_240);
        assertThat(router.overBudget(AGENT, fresh, 450_000, 0)).as("$0.90 read fresh").isFalse();
        assertThat(router.overBudget(AGENT, cached, 450_000, 0)).as("$1.125 if all of it is written").isTrue();
    }

    @Test
    void theTokenBudgetCountsTheRollingMonthToo() {
        ModelRouter router = router(new ModelRouter.Budgets(Map.of(CLAUDE.model(), new TokenBudget(null, null, 3000L)),
                Map.of()), RoutingSettings.defaults(), Map.of());

        for (int i = 0; i < 3; i++) {
            router.spent(AGENT, CLAUDE, PromptUsage.uncached(900), 0);
            this.clock.advance(Duration.ofDays(10));
        }

        assertThat(router.overBudget(AGENT, CLAUDE, 301, 0)).as("2700 spent in the last 30 days").isTrue();

        this.clock.advance(Duration.ofSeconds(1));
        assertThat(router.overBudget(AGENT, CLAUDE, 301, 0)).as("the first spend aged out").isFalse();
    }

    @Test
    void aFailureAnotherModelWouldRepeatStaysWithTheStep() {
        StepFailure unparseable = new StepFailure.Semantic("unparseable", "the reply did not parse");

        assertThat(this.router.failed(CLAUDE, new StepFailureException(unparseable))).isEqualTo(unparseable);
        assertThat(ModelRouter.fallsBack(unparseable)).isFalse();
        assertThat(ModelRouter.fallsBack(this.router.failed(CLAUDE, status(413)))).as("the prompt is the problem")
                .isFalse();
        assertThat(ModelRouter.fallsBack(this.router.failed(CLAUDE, status(400)))).isFalse();
        assertThat(order(this.router, CLAUDE, CODER)).containsExactly(CLAUDE, CODER);
        assertThat(this.router.coolingReason(CLAUDE)).isEmpty();
    }

    @Test
    void aRateLimitWaitsAsLongAsTheProviderAskedUpToTheCap() {
        this.router.failed(CLAUDE, rateLimited("20"));
        this.router.failed(HAIKU, rateLimited("600"));
        this.router.failed(CODER, new NonTransientAiException("429 - slow down"));

        this.clock.advance(Duration.ofSeconds(19));
        assertThat(this.router.coolingReason(CLAUDE)).contains("rate-limited");

        this.clock.advance(Duration.ofSeconds(2));
        assertThat(this.router.coolingReason(CLAUDE)).isEmpty();
        assertThat(this.router.coolingReason(HAIKU)).as("capped at max-retry-after").contains("rate-limited");
        assertThat(this.router.coolingReason(CODER)).as("no header: the plain cooldown").contains("rate-limited");

        this.clock.advance(Duration.ofSeconds(40));
        assertThat(this.router.coolingReason(HAIKU)).isEmpty();
        assertThat(this.router.coolingReason(CODER)).isEmpty();
    }

    @Test
    void aRejectedKeyCoolsEveryModelOnTheProvider() {
        assertThat(this.router.failed(CLAUDE, new UnauthorizedException.Builder().headers(Headers.builder().build())
                .body(BODY).build()).reason()).isEqualTo("unauthorized");

        assertThat(this.router.coolingReason(HAIKU)).contains("unauthorized");
        assertThat(order(this.router, CLAUDE, HAIKU, CODER)).containsExactly(CODER, CLAUDE, HAIKU);

        this.clock.advance(Duration.ofMinutes(31));
        assertThat(this.router.coolingReason(CLAUDE)).isEmpty();
    }

    @Test
    void aSecondRejectionWhileTheProviderCoolsKeepsTheLaterEnd() {
        UnauthorizedException rejected = new UnauthorizedException.Builder().headers(Headers.builder().build())
                .body(BODY).build();

        this.router.failed(CLAUDE, rejected);
        this.clock.advance(Duration.ofMinutes(10));
        assertThat(this.router.failed(HAIKU, rejected).reason()).isEqualTo("unauthorized");
        this.clock.advance(Duration.ofMinutes(21));
        assertThat(this.router.coolingReason(CLAUDE)).contains("unauthorized");
        this.clock.advance(Duration.ofMinutes(10));
        assertThat(this.router.coolingReason(CLAUDE)).isEmpty();
    }

    @Test
    void aSpentAccountReportedTwiceIsSkippedAndNeverCooling() {
        this.router.failed(CLAUDE, spendLimitReached());
        assertThat(this.router.failed(HAIKU, spendLimitReached()).reason()).isEqualTo("spend-limit");

        assertThat(this.router.unusable(HAIKU)).get().extracting(ModelRouter.Skip::reason).isEqualTo(ReasonCode.BUDGET);
        assertThat(this.router.coolingReason(HAIKU)).as("a spent account is skipped, not a last resort").isEmpty();
    }

    @Test
    void aMissingModelAndASpentAccountAreSkippedWithoutACall() {
        this.router.failed(CODER, new NonTransientAiException("404 - {\"error\":\"model not found\"}"));
        this.router.failed(CLAUDE, new RateLimitException.Builder().headers(Headers.builder().build())
                .body(JsonValue.from(Map.of("error", Map.of("type", "rate_limit_error", "message",
                        "enforced_spend_limit_reached"))))
                .build());

        assertThat(this.router.unusable(CODER)).get().extracting(ModelRouter.Skip::reason).isEqualTo(ReasonCode.MISSING);
        assertThat(this.router.unusable(CLAUDE)).get().extracting(ModelRouter.Skip::reason).isEqualTo(ReasonCode.BUDGET);
        assertThat(this.router.unusable(HAIKU)).as("the spend limit is the account's").get()
                .extracting(ModelRouter.Skip::reason).isEqualTo(ReasonCode.BUDGET);
        assertThat(this.router.unusable(JUDGE)).isEmpty();
        assertThat(this.router.coolingReason(CODER)).as("skipped, not a last resort").isEmpty();

        this.clock.advance(Duration.ofMinutes(31));
        assertThat(this.router.unusable(CODER)).as("asked again in case it was pulled").isEmpty();
    }

    @Test
    void aModelTheLimitsCheckDisabledIsSkippedWithTheRefusal() {
        ModelRouter gated = router(model -> {
            if (model.model().equals(JUDGE.model())) {
                throw new ModelLimitsException(model.role(), model.model(), "is profiled with more than it serves");
            }
        });

        assertThat(gated.unusable(JUDGE)).get().satisfies(skip -> {
            assertThat(skip.reason()).isEqualTo(ReasonCode.DISABLED);
            assertThat(skip.cause()).isInstanceOf(ModelLimitsException.class);
        });
        assertThat(gated.unusable(CODER)).isEmpty();
    }

    @Test
    void aModelTheCanaryDroppedIsSkippedUntilItIsRestored() {
        ModelHealth health = new ModelHealth(this.clock);
        ModelRouter router = new ModelRouter(health, new InMemoryTokenLedger(), ModelRouter.Budgets.none(),
                new RoutingSettings(Duration.ofSeconds(60), Duration.ofMinutes(30), Duration.ofSeconds(60), false,
                        null),
                Map.of(), ModelGate.open(), OfflineProviders.classifier(), this.clock);
        health.drop(JUDGE, "canary case ready-cited: the verdict was READY citing []");

        assertThat(router.unusable(JUDGE)).get().extracting(ModelRouter.Skip::reason).isEqualTo(ReasonCode.DRIFTED);
        assertThat(router.forCanary().unusable(JUDGE)).as("the canary still checks it").isEmpty();
        assertThat(router.unusable(CODER)).isEmpty();
        this.clock.advance(Duration.ofDays(1));
        assertThat(router.unusable(JUDGE)).as("no cooldown ends it").isPresent();

        health.restore(JUDGE);

        assertThat(router.unusable(JUDGE)).isEmpty();
    }

    @Test
    void theTokenBudgetCountsTheRollingMinuteAndTheRollingDay() {
        this.router.spent(AGENT, CLAUDE, PromptUsage.uncached(600), 200);

        assertThat(this.router.overBudget(AGENT, CLAUDE, 200, 100)).isTrue();
        assertThat(this.router.overBudget(AGENT, CLAUDE, 100, 100)).as("exactly the limit fits").isFalse();
        assertThat(this.router.overBudget(AGENT, CODER, 1_000_000_000L, 0)).as("no budget configured").isFalse();

        this.clock.advance(Duration.ofSeconds(61));
        assertThat(this.router.overBudget(AGENT, CLAUDE, 300, 0)).isFalse();

        for (int i = 0; i < 4; i++) {
            this.router.spent(AGENT, CLAUDE, PromptUsage.uncached(1000), 0);
            this.clock.advance(Duration.ofSeconds(61));
        }
        assertThat(this.router.overBudget(AGENT, CLAUDE, 300, 0)).as("4800 of 5000 spent today").isTrue();

        this.clock.advance(Duration.ofDays(1));
        assertThat(this.router.overBudget(AGENT, CLAUDE, 300, 0)).isFalse();
    }

    @Test
    void theHeadroomTheProviderReportedIsABudgetUntilItResets() {
        this.router.served(CODER, rateLimit(100_000L, 2000L, Duration.ofSeconds(30)));
        this.router.served(JUDGE, new EmptyRateLimit());
        this.router.served(HAIKU, null);

        assertThat(this.router.overBudget(AGENT, CODER, 1500, 1000)).isTrue();
        assertThat(this.router.overBudget(AGENT, CODER, 1000, 500)).isFalse();
        assertThat(this.router.overBudget(AGENT, JUDGE, 1_000_000L, 0)).as("Ollama reports no limits").isFalse();

        this.clock.advance(Duration.ofSeconds(31));
        assertThat(this.router.overBudget(AGENT, CODER, 1500, 1000)).isFalse();
    }

    @Test
    void aReportWithoutALimitARemainingCountOrAResetKeepsNoHeadroom() {
        this.router.served(CODER, rateLimit(null, 10L, Duration.ofSeconds(30)));
        this.router.served(CODER, rateLimit(100_000L, null, Duration.ofSeconds(30)));
        this.router.served(CODER, rateLimit(100_000L, 10L, null));
        this.router.served(CODER, rateLimit(100_000L, 10L, Duration.ZERO));

        assertThat(this.router.overBudget(AGENT, CODER, 1500, 1000)).isFalse();
        assertThat(new ModelRouter.Budgets(null, null, null))
                .isEqualTo(new ModelRouter.Budgets(Map.of(), Map.of(), Map.of()));
    }

    private ModelRouter router(ModelGate gate) {
        return new ModelRouter(new ModelHealth(this.clock), new InMemoryTokenLedger(),
                new ModelRouter.Budgets(Map.of(CLAUDE.model(), new TokenBudget(1000L, 5000L, null)), Map.of()),
                new RoutingSettings(Duration.ofSeconds(60), Duration.ofMinutes(30), Duration.ofSeconds(60), false,
                        null),
                Map.of(), gate, OfflineProviders.classifier(), this.clock);
    }

    private ModelRouter router(ModelRouter.Budgets budgets, RoutingSettings settings,
            Map<ModelRole, RoutingStrategy> strategies) {
        return new ModelRouter(new ModelHealth(this.clock), new InMemoryTokenLedger(), budgets, settings, strategies,
                ModelGate.open(), OfflineProviders.classifier(), this.clock);
    }

    private static ModelRouter.Budgets agentBudget(AgentCostBudget budget) {
        return new ModelRouter.Budgets(Map.of(), Map.of(), Map.of(AGENT.value(), Map.of(SONNET.model(), budget)));
    }

    /** The order {@code router} gives a design agent's {@code chain}, for a request every model holds. */
    private static List<ResolvedModel> order(ModelRouter router, ResolvedModel... chain) {
        return router.order(ModelRole.DESIGN, Stream.of(chain).map(ModelRouterTest::fitting).toList()).stream()
                .map(CallEstimate::model).toList();
    }

    private static CallEstimate fitting(ResolvedModel model) {
        return new CallEstimate(model, 10_000, 1024, model.profile().usable(), true);
    }

    private static ResolvedModel priced(ModelProvider provider, String name, Double input, Double output) {
        ModelProfile profile = ModelProfile.builder(name).contextWindow(262_144).maxOutputTokens(32_768)
                .prices(input, output).build();
        return new ResolvedModel(ModelRole.DESIGN, provider, name, profile, 1024, null, null);
    }

    private static ResolvedModel cachePriced(PromptCache cache, String ttl) {
        ModelProfile profile = ModelProfile.builder("claude-sonnet-5-5").contextWindow(1_000_000)
                .maxOutputTokens(128_000).prices(2.00, 10.00).cachePrices(0.10, 2.50, 4.00).build();
        return new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, "claude-sonnet-5-5", profile, 1024, null,
                null, null, null, null, null, cache, ttl);
    }

    private static UnexpectedStatusCodeException overloaded() {
        return status(529);
    }

    private static UnexpectedStatusCodeException status(int status) {
        return new UnexpectedStatusCodeException.Builder().statusCode(status).headers(Headers.builder().build())
                .body(BODY).build();
    }

    private static RateLimitException spendLimitReached() {
        return new RateLimitException.Builder().headers(Headers.builder().build())
                .body(JsonValue.from(Map.of("error", Map.of("type", "rate_limit_error", "message",
                        "enforced_spend_limit_reached"))))
                .build();
    }

    private static RateLimitException rateLimited(String retryAfter) {
        return new RateLimitException.Builder().headers(Headers.builder().put("retry-after", retryAfter).build())
                .body(BODY).build();
    }

    private static RateLimit rateLimit(Long limit, Long remaining, Duration reset) {
        return new RateLimit() {
            @Override
            public Long getRequestsLimit() {
                return null;
            }

            @Override
            public Long getRequestsRemaining() {
                return null;
            }

            @Override
            public Duration getRequestsReset() {
                return null;
            }

            @Override
            public Long getTokensLimit() {
                return limit;
            }

            @Override
            public Long getTokensRemaining() {
                return remaining;
            }

            @Override
            public Duration getTokensReset() {
                return reset;
            }
        };
    }
}
