package com.davidparry.factory.admin;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;
import com.embabel.dice.proposition.store.InMemoryPropositionRepository;

import com.davidparry.factory.adapter.improvement.InMemoryImprovementStore;
import com.davidparry.factory.adapter.improvement.LocalChanges;
import com.davidparry.factory.adapter.memory.FactoryContext;
import com.davidparry.factory.adapter.memory.InMemoryContexts;
import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The admin API lists passes and the judgments stored for them, shows a work's run with the
 * contexts and propositions it reads, and a token gates it.
 */
class AdminControllerTest {

    private static final String PROMPT = "factory-core/src/main/resources/prompts/readiness.jinja";

    private static final Instant NOW = Instant.parse("2026-11-23T12:00:00Z");

    private final ImprovementStore store = new InMemoryImprovementStore();

    private final ContextRepository contexts = new InMemoryContexts();

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void passesJudgmentsAndTheWorksMemoryAreReturned() throws Exception {
        UUID pass = this.store.open(new WorkId("billing"), NOW);
        this.store.append(pass, new TurnDraft("readiness", 1, null, "decision", TurnKind.MODEL, "the requirements"));
        this.store.finish(pass, RunStatus.COMPLETED, "tokens=3");
        this.store.saveJudgment(pass, new Judgment("readiness", Verdict.PARTIAL, ChangeKind.INSTRUCTION,
                "ask one question", List.of(new FileEdit(PROMPT, "ask")), null,
                "No pull request can be completed on the remote because git publishing is off."));
        this.store.saveJudgment(pass, new Judgment("design.components", Verdict.MISSED, ChangeKind.CODE,
                "narrow the pack", null, "https://github.com/davidparry/factory-springai/pull/1")
                .withLocal("improve/billing/design-components", "--- a/prompts/design.components.jinja"));
        this.store.markJudged(pass);
        FactoryContext billing = FactoryContext.empty("product:billing");
        billing.addObject(PriorAnswer.person("90 days"));
        this.contexts.save(billing);
        Proposition answer = this.propositions.save(proposition("Keep it 90 days", 0,
                List.of(new EntityMention("retention", "Question", "qa:retention", MentionRole.SUBJECT, Map.of())),
                List.of()));
        this.propositions.save(proposition("Answers about retention", 1, List.of(), List.of(answer.getId())));
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        meters.counter("app.ai.calls").increment();
        meters.counter("embabel.agent.process").increment();
        meters.counter("jvm.threads").increment();
        MockMvc mvc = mvc("", meters);

        JsonNode runs = body(mvc.perform(get("/api/admin/runs")).andExpect(status().isOk()));
        assertThat(runs.get(0).get("work").asString()).isEqualTo("billing");
        assertThat(runs.get(0).get("status").asString()).isEqualTo("completed");
        JsonNode detail = body(mvc.perform(get("/api/admin/runs/" + pass)).andExpect(status().isOk()));
        assertThat(detail.get("turns").get(0).get("payload").asString()).isEqualTo("the requirements");
        assertThat(detail.get("judgments").get(0).get("suggestion").asString()).isEqualTo("ask one question");
        JsonNode improvements = body(mvc.perform(get("/api/admin/improvements")).andExpect(status().isOk()));
        assertThat(improvements.get(0).get("changeKind").asString()).isEqualTo("instruction");
        assertThat(improvements.get(0).get("publishNote").asString())
                .isEqualTo("No pull request can be completed on the remote because git publishing is off.");
        assertThat(improvements.get(0).get("diff").asString()).isEqualTo("--- a/" + PROMPT);
        assertThat(improvements.get(0).get("contexts").toString()).isEqualTo("[\"product:billing\"]");
        assertThat(improvements.get(1).get("branch").asString()).isEqualTo("improve/billing/design-components");
        assertThat(improvements.get(1).get("diff").asString()).isEqualTo("--- a/prompts/design.components.jinja");
        assertThat(improvements.get(0).get("evidence").get(0).get("payload").asString()).isEqualTo("the requirements");
        JsonNode overview = body(mvc.perform(get("/api/admin/overview")).andExpect(status().isOk()));
        assertThat(overview.get("meters").toString()).isEqualTo("[\"app.ai.calls\",\"embabel.agent.process\"]");
        assertThat(overview.get("runsByState").get("JUDGED").asLong()).isEqualTo(1);
        JsonNode events = body(mvc.perform(get("/api/admin/events")).andExpect(status().isOk()));
        assertThat(events).extracting(node -> node.get("detail").asString()).containsExactly("dossier stored",
                "judgment started", "judgment written", "instruction stored", "judgment written",
                "pull request opened");

        JsonNode memory = detail.get("run").get("memory");
        assertThat(memory.get("tokensSpent").asLong()).isEqualTo(42);
        assertThat(memory.get("board").get(0).get("slice").asString()).isEqualTo("RequirementsDocument");
        assertThat(memory.get("board").get(0).get("type").asString()).isEqualTo(RequirementsDocument.class.getName());
        assertThat(memory.get("board").get(0).get("hidden").asBoolean()).isFalse();
        JsonNode entry = memory.get("contexts").get(0).get("entries").get(0);
        assertThat(entry.get("slice").asString()).isEqualTo("PriorAnswer");
        assertThat(this.json.readValue(entry.get("payload").asString(), PriorAnswer.class))
                .isEqualTo(PriorAnswer.person("90 days"));
        assertThat(memory.get("longTerm")).extracting(node -> node.get("level").asInt()).containsExactly(0, 1);
        JsonNode stated = memory.get("longTerm").get(0).get("propositions").get(0);
        assertThat(stated.get("subject").asString()).isEqualTo("qa:retention");
        assertThat(stated.get("type").asString()).isEqualTo("Question");
        assertThat(stated.get("status").asString()).isEqualTo("active");
        JsonNode summary = memory.get("longTerm").get(1).get("propositions").get(0);
        assertThat(summary.get("subject").asString()).isEmpty();
        assertThat(summary.get("type").asString()).isEqualTo(MemoryViews.PROPOSITION);

        JsonNode workLink = body(mvc.perform(get("/api/admin/works/billing")).andExpect(status().isOk()));
        assertThat(workLink.get("runs").get(0).get("id").asString()).isEqualTo(pass.toString());
        assertThat(this.json.readValue(workLink.get("memory").get("board").get(0).get("payload").asString(),
                RequirementsDocument.class)).isEqualTo(new RequirementsDocument("Must do X."));
        JsonNode contextLink = body(mvc.perform(get("/api/admin/contexts/product:billing")).andExpect(status().isOk()));
        assertThat(contextLink.get("runs").get(0).get("id").asString()).isEqualTo(pass.toString());
        assertThat(contextLink.get("longTerm").get(0).get("level").asInt()).isEqualTo(0);

        mvc.perform(delete("/api/admin/improvements/" + pass + "/readiness")).andExpect(status().isNoContent());
        JsonNode afterOne = body(mvc.perform(get("/api/admin/runs/" + pass)).andExpect(status().isOk()));
        assertThat(afterOne.get("judgments")).extracting(node -> node.get("agent").asString())
                .containsExactly("design.components");
        assertThat(afterOne.get("turns")).isNotEmpty();
        mvc.perform(delete("/api/admin/improvements/" + pass + "/design.components"))
                .andExpect(status().isNoContent());
        JsonNode afterBoth = body(mvc.perform(get("/api/admin/runs/" + pass)).andExpect(status().isOk()));
        assertThat(afterBoth.get("turns")).isEmpty();
        assertThat(afterBoth.get("run").get("memory").get("board")).hasSize(1);
        assertThat(afterBoth.get("run").get("memory").get("longTerm")).extracting(node -> node.get("level").asInt())
                .containsExactly(0, 1);
    }

    @Test
    void whatTheStoreAndTheRunsDoNotHaveIsNotFound() throws Exception {
        MockMvc mvc = mvc("", new SimpleMeterRegistry());

        mvc.perform(get("/api/admin/runs/" + UUID.randomUUID())).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/works/shipping")).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/contexts/product:shipping")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/admin/improvements/" + UUID.randomUUID() + "/readiness"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aWorkWithARunButNoPassShowsItsBoard() throws Exception {
        JsonNode work = body(mvc("", new SimpleMeterRegistry()).perform(get("/api/admin/works/billing"))
                .andExpect(status().isOk()));

        assertThat(work.get("runs")).isEmpty();
        assertThat(work.get("memory").get("sessionContexts").toString()).isEqualTo("[\"product:billing\"]");
        assertThat(work.get("memory").get("contexts").get(0).get("entries")).isEmpty();
    }

    @Test
    void aTokenIsRequiredWhenOneIsSet() throws Exception {
        MockMvc open = mvc("", new SimpleMeterRegistry());
        MockMvc gated = mvc("secret", new SimpleMeterRegistry());

        open.perform(get("/api/admin/runs")).andExpect(status().isOk());
        gated.perform(get("/api/admin/runs")).andExpect(status().isUnauthorized());
        gated.perform(get("/api/admin/runs").header("Authorization", "Bearer secret")).andExpect(status().isOk());
    }

    private MockMvc mvc(String token, SimpleMeterRegistry meters) {
        MockEnvironment environment = new MockEnvironment();
        if (!token.isEmpty()) {
            environment.setProperty("factory.admin.token", token);
        }
        return MockMvcBuilders.standaloneSetup(new AdminController(this.store, environment, meters, new FinishedRun(),
                this.contexts, this.propositions, this.json, preview()))
                .setControllerAdvice(new AdminConfig.MissingPass())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder()))
                .addFilters(new AdminTokenFilter(environment))
                .build();
    }

    private static Proposition proposition(String text, int level, List<EntityMention> mentions,
            List<String> abstractedFrom) {
        return Proposition.create(UUID.randomUUID().toString(), "product:billing", text, mentions, 0.9, 0.0, 0.5,
                "agent:readiness", List.of("billing"), NOW, NOW, NOW, PropositionStatus.ACTIVE, level,
                abstractedFrom);
    }

    private static LocalChanges preview() {
        return new LocalChanges() {

            @Override
            public LocalChanges.Prepared prepare(String work, String agent, List<FileEdit> edits) {
                return LocalChanges.Prepared.none();
            }

            @Override
            public String preview(List<FileEdit> edits) {
                return edits.isEmpty() ? null : "--- a/" + edits.getFirst().path();
            }
        };
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }

    /** The finished run of work {@code billing}, which read context {@code product:billing}. */
    private static final class FinishedRun implements Runs {

        private static final WorkId BILLING = new WorkId("billing");

        @Override
        public RunResult start(RunRequest request, String requirements) {
            throw new UnsupportedOperationException("the admin API only reads runs");
        }

        @Override
        public RunResult answer(WorkId work, String text) {
            throw new UnsupportedOperationException("the admin API only reads runs");
        }

        @Override
        public RunResult resume(WorkId work) {
            throw new UnsupportedOperationException("the admin API only reads runs");
        }

        @Override
        public Optional<RunState> state(WorkId work) {
            return BILLING.equals(work) ? Optional.of(new RunState(RunStatus.COMPLETED, null, null,
                    List.of("product:billing"), 1, 2, 42, 1)) : Optional.empty();
        }

        @Override
        public Optional<RunGovernance> governance(WorkId work) {
            return Optional.empty();
        }

        @Override
        public Optional<List<Object>> board(WorkId work) {
            return BILLING.equals(work) ? Optional.of(List.of(new RequirementsDocument("Must do X.")))
                    : Optional.empty();
        }
    }
}
