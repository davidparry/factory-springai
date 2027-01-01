package com.davidparry.factory.adapter.agent;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.errors.UnexpectedStatusCodeException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.retry.TransientAiException;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ModelLimitsException;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.adapter.llm.RoutingStrategy;
import com.davidparry.factory.adapter.llm.TokenBudget;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ContextPlanner;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.RecordingAgentObserver;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** An agent with more than one model: which one answers, and what the attempt records. */
class PackAgentFallbackTest {

    private static final String VALID = "{\"status\":\"READY\",\"confidence\":0.9}";

    private static final AgentId PROBE = new AgentId("probe");

    private static final String CLAUDE = "claude-sonnet-5-5";

    private static final String CODER = "qwen3.6:35b-a3b-coding-mtp-q4_K_M";

    private static final ResolvedModel PRICED_CLAUDE = model(ModelProvider.ANTHROPIC, CLAUDE, 2.0, 10.0);

    private static final ResolvedModel FREE_CODER = model(ModelProvider.OLLAMA, CODER, 0.0, 0.0);

    private static final JsonValue BODY = JsonValue.from(Map.of("error", Map.of("message", "secret requirement text")));

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-30T12:00:00Z"));

    private final RecordingAgentObserver observer = new RecordingAgentObserver();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final AgentSession session = new AgentSession(new WorkId("work-1"));

    private final ScriptedChatModel anthropic = ScriptedChatModel.scripted();

    private final ScriptedChatModel ollama = ScriptedChatModel.scripted();

    /**
     * When the primary model is overloaded, {@link ModelFailover} hands the call to the next model
     * with a prompt planned for its smaller window, and the attempt records how each model fared.
     */
    @Test
    void anOverloadedModelHandsTheCallToTheNextWithAPromptPlannedForItsWindow() {
        this.memory.append(this.session.workId(), this.memory.head(this.session.workId()), Producer.source("seed"),
                List.of(new NewEntry(MemoryId.DECISIONS, "note", "\"" + "decided ".repeat(1500) + "\"")));
        this.anthropic.fails(overloaded());
        this.ollama.respondsWith(VALID);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        Verdict verdict = agent(router(ModelGate.open(), Map.of())).run("are we ready?",
                this.session.withAttempt(attempt));

        assertThat(verdict.status()).isEqualTo("READY");
        assertThat(this.anthropic.callCount()).isEqualTo(1);
        assertThat(this.ollama.callCount()).isEqualTo(1);
        assertThat(this.observer.contexts()).as("all memory fit Claude; the small window got a fill")
                .containsExactly("probe/fit", "probe/fallback");
        assertThat(this.anthropic.lastPrompt().getUserMessage().getText()).contains("decided");
        assertThat(this.ollama.lastPrompt().getUserMessage().getText()).doesNotContain("decided decided");
        assertThat(this.observer.routes()).containsExactly(CLAUDE + "/failed-provider-unavailable", CODER + "/served");
        assertThat(this.observer.calls()).as("each model called is observed on its own")
                .containsExactly("probe/" + CLAUDE, "probe/" + CODER);
        assertThat(attempt.report().model()).isEqualTo(CODER);
        assertThat(attempt.report().routing()).containsExactly(CLAUDE + ":provider-unavailable", CODER + ":served");

        StepAttempt record = attemptRecord();
        assertThat(record.model()).isEqualTo(CODER);
        assertThat(record.routing()).containsExactly(CLAUDE + ":provider-unavailable", CODER + ":served");
        assertThat(this.observer.costs()).as("neither model has prices").isEmpty();
    }

    @Test
    void theAttemptAndTheObserverGetWhatEachCallCostAtTheModelsPrices() {
        this.anthropic.respondsWithUsage(VALID, 1000, 500);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        agent(router(ModelGate.open(), Map.of()), PRICED_CLAUDE, FREE_CODER).run("are we ready?",
                this.session.withAttempt(attempt));

        assertThat(attempt.report().costMicros()).as("1000 x $2 + 500 x $10 per million").isEqualTo(7000);
        assertThat(attemptRecord().costUsd()).isEqualTo(0.007);
        assertThat(this.observer.costs()).containsExactly(CLAUDE + "/0.007");
    }

    @Test
    void aCallThatUsedTheCacheIsCountedInFullAndCostedAtTheCachePrices() {
        this.anthropic.respondsWithUsage(VALID, 100, 500, 800, 100);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));
        ModelProfile cachePriced = ModelProfile.builder(CLAUDE).contextWindow(262144).maxOutputTokens(32768)
                .prices(2.0, 10.0).cachePrices(0.10, 2.50, 4.00).build();

        agent(router(ModelGate.open(), Map.of()),
                new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, CLAUDE, cachePriced, 1024, null, null),
                FREE_CODER).run("are we ready?", this.session.withAttempt(attempt));

        assertThat(attempt.report().promptTokens()).as("read fresh, from the cache and into it").isEqualTo(1000);
        assertThat(attempt.report().costMicros()).as("100 x $2 + 800 x $0.10 + 100 x $2.50 + 500 x $10 per million")
                .isEqualTo(5530);
        assertThat(this.observer.costs()).containsExactly(CLAUDE + "/0.00553");
        assertThat(this.observer.tokens())
                .containsExactly(new RecordingAgentObserver.Tokens(CLAUDE, new PromptUsage(100, 800, 100, 0), 500));
    }

    @Test
    void aCheapestCategoryCallsItsFreeModelBeforeItsPaidOne() {
        this.ollama.respondsWith(VALID);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        agent(router(ModelGate.open(), ModelRouter.Budgets.none(), false,
                Map.of(ModelRole.DESIGN, RoutingStrategy.CHEAPEST)), PRICED_CLAUDE, FREE_CODER)
                .run("are we ready?", this.session.withAttempt(attempt));

        assertThat(this.anthropic.callCount()).isZero();
        assertThat(attempt.report().routing()).containsExactly(CODER + ":served");
        assertThat(attempt.report().costMicros()).isZero();
        assertThat(this.observer.costs()).as("a free model's calls count at nothing").containsExactly(CODER + "/0.0");
    }

    @Test
    void aBestFitCategoryKeepsASmallTaskOnTheSmallWindowAndMovesABigOneUp() {
        this.ollama.respondsWith(VALID);
        this.anthropic.respondsWith(VALID);
        PackAgent<String, Verdict> agent = agent(router(ModelGate.open(), ModelRouter.Budgets.none(), false,
                Map.of(ModelRole.DESIGN, RoutingStrategy.BEST_FIT)));

        agent.run("are we ready?", this.session);
        agent.run("requirement ".repeat(1500), this.session);

        assertThat(this.ollama.callCount()).isEqualTo(1);
        assertThat(this.anthropic.callCount()).isEqualTo(1);
        assertThat(this.observer.routes()).containsExactly(CODER + "/served", CLAUDE + "/served");
        assertThat(this.observer.violations()).as("the big task was never planned for the small window").isEmpty();
    }

    @Test
    void withBudgetAwareRoutingAModelNearItsBudgetLetsTheNextAnswerAndSaysSo() {
        this.ollama.respondsWith(VALID).respondsWith(VALID);
        ModelRouter router = router(ModelGate.open(),
                new ModelRouter.Budgets(Map.of(CLAUDE, new TokenBudget(null, 100_000L, null)), Map.of()), true,
                Map.of());
        router.spent(PROBE, model(ModelProvider.ANTHROPIC, CLAUDE), PromptUsage.uncached(85_000), 0);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        agent(router).run("are we ready?", this.session.withAttempt(attempt));

        assertThat(this.anthropic.callCount()).isZero();
        assertThat(this.observer.routes()).containsExactly(CODER + "/served", CLAUDE + "/skipped-near-budget");
        assertThat(attempt.report().routing()).containsExactly(CLAUDE + ":near-budget", CODER + ":served");
    }

    @Test
    void onlyTheAgentsOwnSpendFillsItsDollarBudgetOnAModel() {
        this.anthropic.respondsWith(VALID);
        this.ollama.respondsWith(VALID);
        ModelRouter router = router(ModelGate.open(), new ModelRouter.Budgets(Map.of(), Map.of(),
                Map.of(PROBE.value(), Map.of(CLAUDE, new AgentCostBudget(null, null, BigDecimal.ONE, null)))), false,
                Map.of());
        router.spent(new AgentId("someone-else"), PRICED_CLAUDE, PromptUsage.uncached(500_000), 0);

        agent(router, PRICED_CLAUDE, FREE_CODER).run("are we ready?", this.session);
        router.spent(PROBE, PRICED_CLAUDE, PromptUsage.uncached(500_000), 0);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#2"));
        agent(router, PRICED_CLAUDE, FREE_CODER).run("are we ready?", this.session.withAttempt(attempt));

        assertThat(this.anthropic.callCount()).as("another agent's dollar did not count").isEqualTo(1);
        assertThat(attempt.report().routing()).containsExactly(CLAUDE + ":budget", CODER + ":served");
    }

    @Test
    void aCallWhoseNextRequestCouldPassItsAgentsPerCallLimitMovesOnWithoutSendingIt() {
        this.anthropic.respondsWithUsage("not json", 1000, 3000);
        this.ollama.respondsWith(VALID);
        ModelRouter router = router(ModelGate.open(), new ModelRouter.Budgets(Map.of(), Map.of(),
                Map.of(PROBE.value(), Map.of(CLAUDE, new AgentCostBudget(new BigDecimal("0.04"), null, null, null)))),
                false, Map.of());
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        assertThat(agent(router, PRICED_CLAUDE, FREE_CODER).run("are we ready?", this.session.withAttempt(attempt))
                .status()).isEqualTo("READY");

        assertThat(this.anthropic.callCount()).as("$0.032 spent, and the repair may cost over $0.01").isEqualTo(1);
        assertThat(attempt.report().routing()).containsExactly(CLAUDE + ":cost-budget", CODER + ":served");
        assertThat(this.observer.routes()).containsExactly(CLAUDE + "/failed-cost-budget", CODER + "/served");
        assertThat(this.observer.violations()).containsExactly("probe/cost-budget");
        assertThat(router.coolingReason(PRICED_CLAUDE)).as("the model is not to blame").isEmpty();
    }

    @Test
    void whileTheFirstModelCoolsDownTheNextRunGoesStraightToTheFallback() {
        this.anthropic.fails(new UnauthorizedException.Builder().headers(Headers.builder().build()).body(BODY).build());
        this.ollama.respondsWith(VALID).respondsWith(VALID);
        PackAgent<String, Verdict> agent = agent(router(ModelGate.open(), Map.of()));

        agent.run("are we ready?", this.session);
        AttemptContext second = AttemptContext.first(new StepKey("probe#2"));
        agent.run("are we ready?", this.session.withAttempt(second));

        assertThat(this.anthropic.callCount()).as("the rejected key is not sent again").isEqualTo(1);
        assertThat(this.observer.routes()).containsExactly(CLAUDE + "/failed-unauthorized", CODER + "/served",
                CODER + "/served", CLAUDE + "/skipped-cooling");
        assertThat(second.report().routing()).containsExactly(CLAUDE + ":cooling", CODER + ":served");
    }

    @Test
    void aBadAnswerIsTheStepsToRetryAndNeverFallsBack() {
        this.anthropic.respondsWithFinish("{\"status\":\"REA", "max_tokens");
        this.ollama.respondsWith(VALID);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        assertThatThrownBy(() -> agent(router(ModelGate.open(), Map.of())).run("are we ready?",
                this.session.withAttempt(attempt)))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().reason()).isEqualTo("output-truncated"));

        assertThat(this.ollama.callCount()).isZero();
        assertThat(attempt.report().model()).as("the model whose answer failed").isEqualTo(CLAUDE);
        assertThat(attempt.report().routing()).containsExactly(CLAUDE + ":output-truncated");
        assertThat(this.observer.routes()).containsExactly(CLAUDE + "/failed-output-truncated");
    }

    @Test
    void aDeliveryJudgeGetsOneTargetedRetryBeforeTheNextJudgeReviewsTheSameCandidate() {
        String path = "src/main/java/Ledger.java";
        String test = "LedgerTest > keepsCharge";
        var red = new TestRun("shop", "core", TestRun.RED, TestRun.FAILED, true, 1, 1, 1, 0, 0,
                List.of(new TestRun.Outcome(test, TestRun.FAILED, "", "", "")), "");
        var evidence = new DeliveryEvidence("candidate-1",
                List.of(new DeliveryEvidence.Change("shop", "core", path, null, "class Ledger {}", List.of("REQ-1"))));
        var brief = new DeliveryBrief("Keep charges", new TechnicalDesign(List.of(), ""), new ScenarioDraft(List.of()),
                new RedTests(List.of(), List.of(), List.of(), red, List.of(red), "red"),
                List.of(new SpecRequirement("shop", "REQ-1", "Keep charges", List.of())),
                new ProjectFacts(List.of()), List.of(), "red", evidence, null);
        var approval = new DeliveryReview(true,
                List.of(new DeliveryReview.Finding("shop", "REQ-1", path, test, "Ledger keeps the charge.")));
        this.anthropic.respondsWith("{\"approved\":true,\"findings\":[]}").respondsWith(
                "{\"approved\":true,\"findings\":[]}");
        this.ollama.respondsWith(JsonFixtures.MAPPER.writeValueAsString(approval));
        AgentId id = AgentId.DEVELOPMENT_VALIDATE;
        var spec = AgentSpec.of(id, DeliveryBrief.class, DeliveryReview.class).modelRole(ModelRole.DESIGN)
                .systemPrompt("Review the candidate.").userMessage(DeliveryBrief::render)
                .options(com.davidparry.factory.domain.agent.AgentOptions.checked((candidate, review) ->
                        com.davidparry.factory.domain.delivery.DeliveryChecks.review(candidate, candidate.evidence(),
                                review)))
                .build();
        var judge = new PackAgent<>(spec,
                List.of(candidate(PRICED_CLAUDE, budget(200_000), this.anthropic),
                        candidate(FREE_CODER, budget(32_768), this.ollama)),
                this.memory, this.codec, JsonFixtures.MAPPER, runtime(router(ModelGate.open(), Map.of())));
        StepKey step = StepKey.of(id, 1);
        assertThatThrownBy(() -> judge.run(brief, this.session.withAttempt(AttemptContext.first(step))))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().detail()).contains("missing requirementIds:", "missing changed files:"));
        assertThat(this.ollama.callCount()).isZero();

        var retry = new AttemptContext(step, 2, "Supply the missing requirementIds.", null, null,
                new AttemptReport());
        assertThat(judge.run(brief, this.session.withAttempt(retry))).isEqualTo(approval);
        assertThat(this.anthropic.lastPrompt().getUserMessage().getText()).contains("Supply the missing requirementIds.");
        assertThat(this.ollama.lastPrompt().getUserMessage().getText()).contains(evidence.fingerprint());
        assertThat(retry.report().routing()).containsExactly(CLAUDE + ":schema-invalid", CODER + ":served");

        var unchecked = new PackAgent<>(spec,
                List.of(candidate(PRICED_CLAUDE, budget(200_000), this.anthropic),
                        candidate(FREE_CODER, budget(32_768), this.ollama)),
                this.memory, this.codec, JsonFixtures.MAPPER, runtime(router(ModelGate.open(), Map.of())));
        this.anthropic.respondsWith("{\"approved\":true,\"findings\":[]}");
        assertThatThrownBy(() -> unchecked.run(brief, this.session)).isInstanceOf(StepFailureException.class);

        var broken = new PackAgent<>(AgentSpec.of(id, DeliveryBrief.class, DeliveryReview.class)
                .modelRole(ModelRole.DESIGN).systemPrompt("Review the candidate.").userMessage(DeliveryBrief::render)
                .options(com.davidparry.factory.domain.agent.AgentOptions.checked((candidate, review) -> {
                    throw new IllegalStateException("evidence store down");
                })).build(),
                List.of(candidate(PRICED_CLAUDE, budget(200_000), this.anthropic),
                        candidate(FREE_CODER, budget(32_768), this.ollama)),
                this.memory, this.codec, JsonFixtures.MAPPER, runtime(router(ModelGate.open(), Map.of())));
        this.anthropic.respondsWith(JsonFixtures.MAPPER.writeValueAsString(approval));
        assertThatThrownBy(() -> broken.run(brief, this.session.withAttempt(AttemptContext.first(step))))
                .isInstanceOf(IllegalStateException.class).hasMessage("evidence store down");
    }

    @Test
    void aModelWithoutAlternativesFailsExactlyAsItDidBefore() {
        TransientAiException unavailable = new TransientAiException("503 - Service Unavailable");
        this.ollama.fails(unavailable).respondsWith(VALID);
        ModelRouter router = router(ModelGate.open(), Map.of());
        PackAgent<String, Verdict> judge = new PackAgent<>(spec(),
                List.of(candidate(model(ModelProvider.OLLAMA, CODER), budget(32768), this.ollama)), this.memory,
                this.codec, JsonFixtures.MAPPER, runtime(router));

        assertThatThrownBy(() -> judge.run("are we ready?", this.session)).isSameAs(unavailable);
        assertThat(judge.run("are we ready?", this.session).status()).as("cooling is a last resort, not a ban")
                .isEqualTo("READY");
    }

    @Test
    void whenEveryModelIsDownTheStepSeesATransientNoModelAvailable() {
        this.anthropic.fails(overloaded());
        this.ollama.fails(new TransientAiException("503 - Service Unavailable"));
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        assertThatThrownBy(() -> agent(router(ModelGate.open(), Map.of())).run("are we ready?",
                this.session.withAttempt(attempt)))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Transient.class);
                    assertThat(ex.failure().reason()).isEqualTo("no-model-available");
                    assertThat(ex.failure().detail()).contains(CLAUDE + ":provider-unavailable")
                            .contains(CODER + ":provider-unavailable")
                            .doesNotContain("secret");
                });
        assertThat(attempt.report().model()).isNull();
    }

    @Test
    void aModelOverItsTokenBudgetOrDisabledIsSkippedWithoutACall() {
        this.ollama.respondsWith(VALID).respondsWith(VALID);
        ModelGate claudeDisabled = resolved -> {
            if (resolved.model().equals(CLAUDE)) {
                throw new ModelLimitsException(resolved.role(), resolved.model(), "is profiled with more than it serves");
            }
        };

        agent(router(ModelGate.open(), Map.of(CLAUDE, new TokenBudget(10L, null, null)))).run("are we ready?",
                this.session);
        agent(router(claudeDisabled, Map.of())).run("are we ready?", this.session);

        assertThat(this.anthropic.callCount()).isZero();
        assertThat(this.observer.routes()).containsExactly(CLAUDE + "/skipped-budget", CODER + "/served",
                CLAUDE + "/skipped-disabled", CODER + "/served");
        assertThat(this.observer.calls()).as("a skipped model makes no call to observe")
                .containsExactly("probe/" + CODER, "probe/" + CODER);
    }

    @Test
    void aFallbackTheTaskCannotFitIsSkippedAndOnlyTheFirstModelsRefusalIsRethrown() {
        this.anthropic.fails(overloaded());
        ModelCandidate tiny = candidate(model(ModelProvider.OLLAMA, CODER), new ContextBudget(1300, 100, 1100),
                this.ollama);
        ModelRouter router = router(ModelGate.open(), Map.of());
        PackAgent<String, Verdict> agent = new PackAgent<>(spec(),
                List.of(candidate(model(ModelProvider.ANTHROPIC, CLAUDE), budget(200_000), this.anthropic), tiny),
                this.memory, this.codec, JsonFixtures.MAPPER, runtime(router));

        assertThatThrownBy(() -> agent.run("requirement ".repeat(400), this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Transient.class);
                    assertThat(ex.failure().detail()).contains(CODER + ":context-budget");
                });
        assertThat(this.ollama.callCount()).isZero();
        assertThat(this.observer.violations()).containsExactly("probe/context-budget");
    }

    @Test
    void theFallbackPlansAgainstTheMemoryThePrimaryChose() {
        List<NewEntry> answers = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            answers.add(new NewEntry(MemoryId.PRIOR_QA, "String", "\"answer " + i + ": " + "decided ".repeat(150) + "\""));
        }
        this.memory.append(this.session.workId(), this.memory.head(this.session.workId()), Producer.source("seed"),
                answers);
        List<String> asked = new ArrayList<>();
        MemorySelector selector = (agent, task, candidates, room) -> {
            asked.add(agent.value());
            return Optional.of(new ContextSelection(List.of(candidates.getFirst().id()), 0.9, "the latest answer"));
        };
        this.anthropic.fails(overloaded());
        this.ollama.respondsWith(VALID);
        AgentSpec<String, Verdict> spec = AgentSpec.of(PROBE, String.class, Verdict.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .readAllMemories(MemoryId.PRIOR_QA)
                .build();
        PackAgent<String, Verdict> agent = new PackAgent<>(spec,
                List.of(selecting(model(ModelProvider.ANTHROPIC, CLAUDE), this.anthropic, selector),
                        selecting(model(ModelProvider.OLLAMA, CODER), this.ollama, selector)),
                this.memory, this.codec, JsonFixtures.MAPPER, runtime(router(ModelGate.open(), Map.of())));

        assertThat(agent.run("are we ready?", this.session).status()).isEqualTo("READY");
        assertThat(this.observer.contexts()).containsExactly("probe/selected", "probe/selected");
        assertThat(asked).as("the fallback reuses the primary's choice").containsExactly("probe");
        assertThat(this.ollama.lastPrompt().getUserMessage().getText()).contains("answer 6:")
                .doesNotContain("answer 5:");
    }

    @Test
    void anAgentNeedsAModelToRunOn() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PackAgent<>(spec(), List.of(), this.memory,
                this.codec, JsonFixtures.MAPPER, runtime(router(ModelGate.open(), Map.of()))))
                .withMessage("Agent 'probe' has no model to run on");
    }

    @Test
    void aModelWithoutAProfileKeepsTheConfiguredOrder() {
        this.anthropic.fails(overloaded());
        this.ollama.respondsWith(VALID);
        ModelCandidate unprofiled = TestAgents.unprofiled(client(this.ollama, ModelProvider.OLLAMA)).getFirst();
        PackAgent<String, Verdict> agent = new PackAgent<>(spec(),
                List.of(candidate(model(ModelProvider.ANTHROPIC, CLAUDE), budget(200_000), this.anthropic), unprofiled),
                this.memory, this.codec, JsonFixtures.MAPPER, runtime(router(ModelGate.open(), Map.of())));

        assertThat(agent.run("are we ready?", this.session).status()).isEqualTo("READY");
        assertThat(this.observer.routes()).containsExactly(CLAUDE + "/failed-provider-unavailable");
    }

    @Test
    void whenEveryModelIsSkippedTheStepSeesNoModelAvailableTransientOnlyForABudget() {
        TokenBudget spent = new TokenBudget(10L, null, null);
        ModelCandidate tiny = candidate(model(ModelProvider.OLLAMA, CODER), new ContextBudget(1300, 100, 1100),
                this.ollama);
        PackAgent<String, Verdict> disabledThenTooSmall = new PackAgent<>(spec(),
                List.of(candidate(model(ModelProvider.ANTHROPIC, CLAUDE), budget(200_000), this.anthropic), tiny),
                this.memory, this.codec, JsonFixtures.MAPPER, runtime(router(disabled(CLAUDE), Map.of())));

        assertThatThrownBy(() -> agent(router(ModelGate.open(), Map.of(CLAUDE, spent, CODER, spent)))
                .run("are we ready?", this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Transient.class);
                    assertThat(ex.failure().detail())
                            .isEqualTo("no model could take the call: " + CLAUDE + ":budget, " + CODER + ":budget");
                });
        assertThatThrownBy(() -> disabledThenTooSmall.run("requirement ".repeat(400), this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
                    assertThat(ex.failure().detail()).isEqualTo(
                            "no model could take the call: " + CLAUDE + ":disabled, " + CODER + ":context-budget");
                });
        assertThat(this.anthropic.callCount()).isZero();
        assertThat(this.ollama.callCount()).isZero();
    }

    @Test
    void whenEveryModelIsDisabledTheFirstRefusalIsRethrown() {
        ModelGate bothDisabled = resolved -> {
            throw new ModelLimitsException(resolved.role(), resolved.model(), "is profiled with more than it serves");
        };

        assertThatThrownBy(() -> agent(router(bothDisabled, Map.of())).run("are we ready?", this.session))
                .isInstanceOf(ModelLimitsException.class)
                .hasMessageStartingWith("Model '" + CLAUDE + "'");
    }

    @Test
    void modelsThatFailForGoodGiveTheFirstFailureUnlessABudgetCouldFreeUp() {
        this.anthropic.fails(unauthorized()).fails(unauthorized());
        this.ollama.fails(unauthorized());

        assertThatThrownBy(() -> agent(router(ModelGate.open(), Map.of())).run("are we ready?", this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
                    assertThat(ex.failure().is(ReasonCode.UNAUTHORIZED)).isTrue();
                });
        assertThatThrownBy(() -> agent(router(ModelGate.open(), Map.of(CODER, new TokenBudget(10L, null, null))))
                .run("are we ready?", this.session))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Transient.class);
                    assertThat(ex.failure().detail()).isEqualTo(
                            "no model could take the call: " + CLAUDE + ":unauthorized, " + CODER + ":budget");
                });
    }

    private static ModelCandidate selecting(ResolvedModel model, ScriptedChatModel chat, MemorySelector selector) {
        CalibratedTokenEstimator estimator = TestAgents.estimator();
        return new ModelCandidate(model, client(chat, model.provider()), budget(2000), estimator,
                new ContextPlanner(estimator, selector));
    }

    private static ModelGate disabled(String name) {
        return resolved -> {
            if (resolved.model().equals(name)) {
                throw new ModelLimitsException(resolved.role(), resolved.model(), "is profiled with more than it serves");
            }
        };
    }

    private static UnauthorizedException unauthorized() {
        return new UnauthorizedException.Builder().headers(Headers.builder().build()).body(BODY).build();
    }

    private StepAttempt attemptRecord() {
        return this.codec.decode(this.memory.latest(this.session.workId(), MemoryId.ATTEMPTS).orElseThrow(),
                StepAttempt.class);
    }

    private PackAgent<String, Verdict> agent(ModelRouter router) {
        return agent(router, model(ModelProvider.ANTHROPIC, CLAUDE), model(ModelProvider.OLLAMA, CODER));
    }

    /** {@code primary} on Anthropic with a large window, then {@code fallback} on Ollama with a small one. */
    private PackAgent<String, Verdict> agent(ModelRouter router, ResolvedModel primary, ResolvedModel fallback) {
        return new PackAgent<>(spec(), List.of(candidate(primary, budget(200_000), this.anthropic),
                candidate(fallback, budget(2000), this.ollama)), this.memory, this.codec, JsonFixtures.MAPPER,
                runtime(router));
    }

    private AgentRuntime runtime(ModelRouter router) {
        return TestAgents.runtime(this.observer, TestAgents.longTerm(), router);
    }

    private static ModelCandidate candidate(ResolvedModel model, ContextBudget budget, ScriptedChatModel chat) {
        return TestAgents.candidate(model, client(chat, model.provider()), budget);
    }

    private ModelRouter router(ModelGate gate, Map<String, TokenBudget> budgets) {
        return router(gate, new ModelRouter.Budgets(budgets, Map.of()), false, Map.of());
    }

    private ModelRouter router(ModelGate gate, ModelRouter.Budgets budgets, boolean budgetAware,
            Map<ModelRole, RoutingStrategy> strategies) {
        return new ModelRouter(new ModelHealth(this.clock), new InMemoryTokenLedger(), budgets,
                new RoutingSettings(Duration.ofSeconds(60), Duration.ofMinutes(30), Duration.ofSeconds(60), budgetAware,
                        null),
                strategies, gate, OfflineProviders.classifier(), this.clock);
    }

    private static ChatClient client(ScriptedChatModel model, ModelProvider provider) {
        return ChatClient.builder(model).defaultSystem("You are a probe.")
                .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(provider)))
                .build();
    }

    private static AgentSpec<String, Verdict> spec() {
        return AgentSpec.of(new AgentId("probe"), String.class, Verdict.class)
                .modelRole(ModelRole.DESIGN)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .readMemories(MemoryId.DECISIONS)
                .build();
    }

    private static ContextBudget budget(int usable) {
        return new ContextBudget(usable, 100, 1100);
    }

    private static ResolvedModel model(ModelProvider provider, String name) {
        return model(provider, name, null, null);
    }

    private static ResolvedModel model(ModelProvider provider, String name, Double input, Double output) {
        ModelProfile profile = ModelProfile.builder(name).contextWindow(262144).maxOutputTokens(32768)
                .prices(input, output).build();
        return new ResolvedModel(ModelRole.DESIGN, provider, name, profile, 1024, null, null);
    }

    private static UnexpectedStatusCodeException overloaded() {
        return new UnexpectedStatusCodeException.Builder().statusCode(529).headers(Headers.builder().build())
                .body(BODY).build();
    }

    record Verdict(String status, double confidence) {
    }
}
