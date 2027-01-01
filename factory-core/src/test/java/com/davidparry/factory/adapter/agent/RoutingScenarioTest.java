package com.davidparry.factory.adapter.agent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.adapter.llm.RoutingStrategy;
import com.davidparry.factory.adapter.llm.TokenLedger;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.observability.MeteredWorkflowObserver;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Short/long/short on the real router and meters. Only provider replies and their usage are scripted. */
class RoutingScenarioTest {

    private static final AgentId DESIGN = AgentId.DESIGN_COMPONENTS;

    private static final Instant NOW = Instant.parse("2026-10-30T12:00:00Z");

    private static final String VALID = "{\"status\":\"READY\",\"confidence\":0.9}";

    private static final String SHORT = "Refund a settled card payment";

    private static final List<String> STORIES = List.of(SHORT, "requirement ".repeat(3500), SHORT);

    private static final Model CODER = new Model("coder", 8000, 15, 100, 110);

    private static final Model SMALL = new Model("small", 2000, 1, 200, 150);

    // The fallback also serves the long story; its reported input must reflect that full prompt.
    private static final Model FALLBACK = new Model("fallback", 12000, 5, 3800, 200);

    private static final List<Model> CHAIN = List.of(CODER, SMALL, FALLBACK);

    @Test
    void orderedTriesTheConfiguredOrderIncludingTheModelThatCannotFit() {
        scenario(RoutingStrategy.ORDERED,
                new Expected(List.of(CODER), "coder:served"),
                new Expected(List.of(FALLBACK), "coder:budget", "small:context-budget", "fallback:served"),
                new Expected(List.of(SMALL, FALLBACK), "coder:budget", "small:cost-budget", "fallback:served"));
    }

    @Test
    void cheapestUsesTheLowestAffordableReservationThatFits() {
        scenario(RoutingStrategy.CHEAPEST,
                new Expected(List.of(SMALL, FALLBACK), "small:cost-budget", "fallback:served"),
                new Expected(List.of(FALLBACK), "fallback:served"),
                new Expected(List.of(FALLBACK), "small:budget", "fallback:served"));
    }

    @Test
    void bestFitUsesTheSmallestWindowThatFitsAndStillHasBudget() {
        scenario(RoutingStrategy.BEST_FIT,
                new Expected(List.of(SMALL, CODER), "coder:served", "small:cost-budget"),
                new Expected(List.of(FALLBACK), "coder:budget", "fallback:served"),
                new Expected(List.of(FALLBACK), "coder:budget", "small:budget", "fallback:served"));
    }

    private static void scenario(RoutingStrategy strategy, Expected... expected) {
        MutableClock clock = new MutableClock(NOW);
        TokenLedger ledger = new InMemoryTokenLedger();
        ModelRouter router = new ModelRouter(new ModelHealth(clock), ledger,
                new ModelRouter.Budgets(Map.of(), Map.of(CODER.name(), CODER.dailyBudget(),
                        SMALL.name(), SMALL.dailyBudget())),
                RoutingSettings.defaults(), Map.of(ModelRole.DESIGN, strategy), ModelGate.open(),
                OfflineProviders.classifier(), clock);
        Map<Model, ScriptedChatModel> replies = Map.of(
                CODER, CODER.script(1), SMALL, SMALL.script(1), FALLBACK, FALLBACK.script(3));

        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        try {
            var runtime = TestAgents.runtime(new MeteredWorkflowObserver(meters), TestAgents.longTerm(), router);
            var memory = new InMemoryMemoryStore(clock);
            var judge = new PackAgent<>(spec(AgentId.READINESS, ModelRole.DECISION),
                    List.of(FALLBACK.candidate(ModelRole.DECISION, FALLBACK.script(STORIES.size()))),
                    memory, JsonFixtures.codec(), JsonFixtures.MAPPER, runtime);
            var design = new PackAgent<>(spec(DESIGN, ModelRole.DESIGN),
                    CHAIN.stream().map(model -> model.candidate(ModelRole.DESIGN, replies.get(model))).toList(),
                    memory, JsonFixtures.codec(), JsonFixtures.MAPPER, runtime);
            Map<String, Double> expectedRoutes = new HashMap<>();
            Map<Model, Integer> totalCalls = new HashMap<>();
            for (int i = 0; i < STORIES.size(); i++) {
                Expected run = expected[i];
                AgentSession session = new AgentSession(new WorkId("routing-" + i));
                assertThat(judge.run(STORIES.get(i), session).status()).isEqualTo("READY");
                AttemptContext attempt = AttemptContext.first(StepKey.of(DESIGN, i + 1));
                assertThat(design.run(STORIES.get(i), session.withAttempt(attempt)).status()).isEqualTo("READY");
                var report = attempt.report();
                assertThat(report.model()).as("request %d's serving model", i + 1)
                        .isEqualTo(run.calls().getLast().name());
                assertThat(report.routing()).as("request %d's exact route", i + 1).containsExactly(run.routes());
                assertThat(report.promptTokens()).isEqualTo(run.calls().stream().mapToInt(Model::input).sum());
                assertThat(report.completionTokens()).isEqualTo(run.calls().stream().mapToInt(Model::output).sum());
                assertThat(report.costMicros()).isEqualTo(run.calls().stream().mapToInt(Model::costMicros).sum());
                run.calls().forEach(model -> totalCalls.merge(model, 1, Integer::sum));
                for (String route : run.routes()) {
                    expectedRoutes.merge(meterRoute(route), 1.0, Double::sum);
                }
                for (Model model : CHAIN) {
                    assertThat(replies.get(model).callCount()).as("%s calls after request %d", model.name(), i + 1)
                            .isEqualTo(totalCalls.getOrDefault(model, 0));
                }
            }
            assertThat(meters.find(AppMeters.MODEL_ROUTE).tag("step", DESIGN.value()).counters().stream()
                    .collect(Collectors.toMap(counter -> counter.getId().getTag("model") + ":"
                            + counter.getId().getTag("outcome"), Counter::count))).isEqualTo(expectedRoutes);
            for (Model model : CHAIN) {
                int calls = totalCalls.getOrDefault(model, 0);
                // Every request also ran readiness on the fallback model; the ledger includes both
                // agents, whereas the design meters below must contain only design's calls.
                int allCalls = calls + (model == FALLBACK ? STORIES.size() : 0);
                TokenLedger.Spend spend = ledger.spentSince(model.name(), NOW.minusSeconds(1));
                assertThat(spend.tokens()).isEqualTo(allCalls * (model.input() + model.output()));
                assertThat(spend.costMicros()).isEqualTo(allCalls * model.costMicros());
                var costs = meters.find(AppMeters.MODEL_COST).tags("step", DESIGN.value(), "model", model.name());
                if (calls == 0) {
                    assertThat(costs.counter()).isNull();
                }
                else {
                    assertThat(costs.counter().count()).isCloseTo(calls * model.costMicros() / 1_000_000.0, within(1e-9));
                    assertThat(meters.get(AppMeters.MODEL_TOKENS)
                            .tags("step", DESIGN.value(), "model", model.name(), "type", "input").counter().count())
                            .isEqualTo(calls * model.input());
                    assertThat(meters.get(AppMeters.MODEL_TOKENS)
                            .tags("step", DESIGN.value(), "model", model.name(), "type", "output").counter().count())
                            .isEqualTo(calls * model.output());
                }
            }
        }
        finally {
            meters.close();
        }
    }

    private static AgentSpec<String, Verdict> spec(AgentId agent, ModelRole role) {
        return AgentSpec.of(agent, String.class, Verdict.class)
                .modelRole(role).systemPrompt("You are a probe.").userMessage(input -> input).build();
    }

    private static String meterRoute(String route) {
        String[] parts = route.split(":");
        return parts[0] + ":" + switch (parts[1]) {
            case "served" -> "served";
            case "cost-budget" -> "failed-cost-budget";
            default -> "skipped-" + parts[1];
        };
    }

    private record Expected(List<Model> calls, String... routes) {
    }

    record Verdict(String status, double confidence) {
    }

    private record Model(String name, int usable, int price, int input, int output) {

        private static final int REPLY_RESERVE = 1024;

        CostBudget dailyBudget() {
            return new CostBudget(null, BigDecimal.valueOf((long) this.price * REPLY_RESERVE, 6), null);
        }

        int costMicros() {
            return this.output * this.price;
        }

        ScriptedChatModel script(int calls) {
            ScriptedChatModel chat = ScriptedChatModel.scripted();
            for (int i = 0; i < calls; i++) {
                // The small model spends part of its daily reservation on an invalid reply. A
                // schema repair's next reservation no longer fits; it falls back without sending it.
                chat.respondsWithUsage(this == SMALL ? "not json" : VALID, this.input, this.output);
            }
            return chat;
        }

        ModelCandidate candidate(ModelRole role, ScriptedChatModel chat) {
            ModelProfile profile = ModelProfile.builder(this.name).contextWindow(this.usable * 2)
                    .maxOutputTokens(REPLY_RESERVE).prices(0.0, (double) this.price).build();
            ResolvedModel model = new ResolvedModel(role, ModelProvider.OLLAMA, this.name, profile,
                    REPLY_RESERVE, null, null);
            ChatClient client = ChatClient.builder(chat).defaultSystem("You are a probe.")
                    .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(ModelProvider.OLLAMA))).build();
            return TestAgents.candidate(model, client, new ContextBudget(this.usable, 100, REPLY_RESERVE + 100));
        }
    }
}
