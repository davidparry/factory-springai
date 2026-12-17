package com.davidparry.factory.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.improvement.InMemoryImprovementStore;
import com.davidparry.factory.adapter.improvement.LocalChanges;
import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The admin API lists passes and the judgments stored for them, and a token gates it. */
class AdminControllerTest {

    private final ImprovementStore store = new InMemoryImprovementStore();

    private final MemoryStore boards = new InMemoryMemoryStore(Clock.systemUTC());

    private final ContextRepository contexts = new InMemoryContextRepository();

    private final PropositionRepository propositions = new InMemoryPropositionRepository();

    private final MemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void runsAndJudgmentsAreReturned() throws Exception {
        var pass = this.store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z"));
        this.store.append(pass, new TurnDraft("readiness", 1, null, "decision", TurnKind.MODEL, "the requirements"));
        this.store.finish(pass, RunStatus.COMPLETED, "tokens=3");
        this.store.saveJudgment(pass, new Judgment("readiness", Verdict.PARTIAL, ChangeKind.INSTRUCTION,
                "ask one question", List.of(new FileEdit("agents/readiness/system.md", "ask")), null,
                "No pull request can be completed on the remote because git publishing is off."));
        this.store.saveJudgment(pass, new Judgment("design.components", Verdict.MISSED, ChangeKind.CODE,
                "narrow the pack", null, "https://github.com/davidparry/factory-springai/pull/1")
                .withLocal("improve/billing/design-components", "--- a/agents/design-components/system.md"));
        this.store.markJudged(pass);
        WorkId work = new WorkId("billing");
        Instant now = Instant.parse("2026-11-23T12:00:00Z");
        this.boards.append(work, 0, Producer.human(),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, "Must do X.")));
        this.boards.append(work, this.boards.head(work), Producer.source("coordinator"), List.of(this.codec.entry(
                MemoryId.RUN_STATUS, new RunState(RunStatus.COMPLETED, null, null, List.of("product:billing"), 1, 2,
                        42, 1))));
        MemoryContext context = this.contexts.createWithId(new ContextId("product:billing"));
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "90 days", "human:human", 1));
        this.contexts.save(context);
        this.propositions.save(Proposition.stated(new ContextId("product:billing"), "retention", "Keep it 90 days",
                KnowledgeType.EPISODIC, 0.9, 0.5, 0, false, null, "agent:readiness", now));
        this.propositions.save(Proposition.stated(new ContextId("product:billing"), "summary:procedural",
                "Answers about retention", KnowledgeType.PROCEDURAL, 0.8, 0.4, 0, false, null, "agent:readiness", now)
                .withLevel(1));
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        meters.counter("app.ai.calls").increment();
        MockMvc mvc = mvc(this.store, "", meters);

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
        assertThat(improvements.get(0).get("diff").asString()).contains("agents/readiness/system.md");
        assertThat(improvements.get(1).get("branch").asString()).isEqualTo("improve/billing/design-components");
        assertThat(improvements.get(1).get("diff").asString()).contains("--- a/agents/design-components/system.md");
        assertThat(improvements.get(0).get("evidence").get(0).get("payload").asString()).isEqualTo("the requirements");
        JsonNode overview = body(mvc.perform(get("/api/admin/overview")).andExpect(status().isOk()));
        assertThat(overview.get("meters").get(0).asString()).isEqualTo("app.ai.calls");
        JsonNode events = body(mvc.perform(get("/api/admin/events")).andExpect(status().isOk()));
        assertThat(events).extracting(node -> node.get("detail").asString()).containsExactly("dossier stored",
                "judgment started", "judgment written", "instruction stored", "judgment written",
                "pull request opened");
        JsonNode memory = detail.get("run").get("memory");
        assertThat(memory.get("tokensSpent").asLong()).isEqualTo(42);
        assertThat(memory.get("board").get(0).get("slice").asString()).isEqualTo("requirements");
        assertThat(memory.get("contexts").get(0).get("entries").get(0).get("payload").asString()).isEqualTo("90 days");
        assertThat(memory.get("longTerm")).extracting(node -> node.get("level").asInt()).containsExactly(0, 1);
        JsonNode workLink = body(mvc.perform(get("/api/admin/works/billing")).andExpect(status().isOk()));
        assertThat(workLink.get("runs").get(0).get("id").asString()).isEqualTo(pass.toString());
        assertThat(workLink.get("memory").get("board").get(0).get("payload").asString()).isEqualTo("Must do X.");
        JsonNode contextLink = body(mvc.perform(get("/api/admin/contexts/product:billing")).andExpect(status().isOk()));
        assertThat(contextLink.get("runs").get(0).get("id").asString()).isEqualTo(pass.toString());
        assertThat(contextLink.get("longTerm").get(0).get("level").asInt()).isEqualTo(0);
        mvc.perform(delete("/api/admin/improvements/" + pass + "/readiness")).andExpect(status().isNoContent());
        JsonNode afterOne = body(mvc.perform(get("/api/admin/runs/" + pass)).andExpect(status().isOk()));
        assertThat(afterOne.get("turns")).extracting(node -> node.get("payload").asString()).contains("the requirements")
                .doesNotContain("ask one question");
        mvc.perform(delete("/api/admin/improvements/" + pass + "/design.components"))
                .andExpect(status().isNoContent());
        JsonNode afterBoth = body(mvc.perform(get("/api/admin/runs/" + pass)).andExpect(status().isOk()));
        assertThat(afterBoth.get("turns")).isEmpty();
        assertThat(afterBoth.get("run").get("memory").get("board").get(0).get("payload").asString())
                .isEqualTo("Must do X.");
        assertThat(afterBoth.get("run").get("memory").get("longTerm")).extracting(node -> node.get("level").asInt())
                .containsExactly(0, 1);
        mvc.perform(get("/api/admin/runs/" + java.util.UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void theBoardLeavesOutTheRunEnginesCheckpoints() throws Exception {
        WorkId work = new WorkId("billing");
        this.boards.append(work, 0, Producer.human(), List.of(this.codec.entry(MemoryId.REQUIREMENTS, "Must do X.")));
        this.boards.append(work, this.boards.head(work), Producer.source("checkpoints"),
                List.of(new NewEntry(MemoryId.CHECKPOINTS, "ResumeState", "{\"type\":\"graph\"}")));
        MockMvc mvc = mvc(this.store, "", new SimpleMeterRegistry());

        JsonNode board = body(mvc.perform(get("/api/admin/works/billing")).andExpect(status().isOk())).get("memory")
                .get("board");

        assertThat(board).extracting(node -> node.get("slice").asString()).containsExactly("requirements");
    }

    @Test
    void anOpenPassHasNoStatusOrEventsAndAPendingOneShowsOnlyItsDossier() throws Exception {
        UUID open = this.store.open(new WorkId("open"), Instant.parse("2026-11-23T12:00:00Z"));
        UUID pending = this.store.open(new WorkId("pending"), Instant.parse("2026-11-23T12:01:00Z"));
        this.store.finish(pending, RunStatus.FAILED, "tokens=1");
        MockMvc mvc = mvc(this.store, "", new SimpleMeterRegistry());

        JsonNode runs = body(mvc.perform(get("/api/admin/runs")).andExpect(status().isOk()));
        JsonNode events = body(mvc.perform(get("/api/admin/events")).andExpect(status().isOk()));
        JsonNode work = body(mvc.perform(get("/api/admin/works/open")).andExpect(status().isOk()));

        assertThat(runs).extracting(node -> node.get("state").asString()).containsExactly("OPEN", "PENDING");
        assertThat(runs.get(0).get("status").isNull()).isTrue();
        assertThat(events).extracting(node -> node.get("work").asString() + ": " + node.get("detail").asString())
                .containsExactly("pending: dossier stored");
        assertThat(work.get("runs").get(0).get("id").asString()).isEqualTo(open.toString());
        assertThat(work.get("runs").get(0).get("status").isNull()).isTrue();
    }

    @Test
    void unknownWorkAnUnknownContextAndAMissingSuggestionAreNotFound() throws Exception {
        UUID pass = this.store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z"));
        this.store.finish(pass, RunStatus.COMPLETED, "tokens=1");
        MockMvc mvc = mvc(this.store, "", new SimpleMeterRegistry());

        mvc.perform(get("/api/admin/works/nothing")).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/contexts/product:nothing")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/admin/improvements/" + pass + "/readiness")).andExpect(status().isNotFound());
    }

    @Test
    void aContextIsFoundThroughTheRunsThatUsedItOrThroughItsPropositionsAlone() throws Exception {
        WorkId work = new WorkId("billing");
        UUID pass = this.store.open(work, Instant.parse("2026-11-23T12:00:00Z"));
        this.boards.append(work, 0, Producer.source("coordinator"), List.of(this.codec.entry(MemoryId.RUN_STATUS,
                new RunState(RunStatus.COMPLETED, null, null, List.of("product:used"), 1, 2, 0, 1))));
        this.propositions.save(Proposition.stated(new ContextId("product:kept"), "retention", "Keep it 90 days",
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null, "agent:readiness",
                Instant.parse("2026-11-23T12:00:00Z")));
        MockMvc mvc = mvc(this.store, "", new SimpleMeterRegistry());

        JsonNode used = body(mvc.perform(get("/api/admin/contexts/product:used")).andExpect(status().isOk()));
        JsonNode kept = body(mvc.perform(get("/api/admin/contexts/product:kept")).andExpect(status().isOk()));

        assertThat(used.get("runs").get(0).get("id").asString()).isEqualTo(pass.toString());
        assertThat(used.get("entries")).isEmpty();
        assertThat(used.get("version").isNull()).as("a context that is not stored has no version").isTrue();
        assertThat(kept.get("runs")).isEmpty();
        assertThat(kept.get("longTerm").get(0).get("level").asInt()).isEqualTo(0);
    }

    /**
     * A run's memory names whose it is, with the repository only when the run may read it, and the
     * newest session projection; a context shows its version and where each entry came from, and a
     * statement the authority it counts with.
     */
    @Test
    void theViewsShowScopeAuthorityStatusGenerationVersionAndOrigin() throws Exception {
        WorkId work = new WorkId("billing");
        WorkId restricted = new WorkId("private");
        this.store.open(work, Instant.parse("2026-11-23T12:00:00Z"));
        this.store.open(restricted, Instant.parse("2026-11-23T12:01:00Z"));
        new RunBoard(this.boards, this.codec, work).record(ApplicationLocator.parse("https://github.com/acme/billing"));
        new RunBoard(this.boards, this.codec, restricted).record(ApplicationLocator.parse("git@github.com:acme/private"));
        this.boards.append(work, this.boards.head(work), Producer.source("session-projector"),
                List.of(new NewEntry(MemoryId.SESSION_VIEW, "SessionView", "{}")));
        this.boards.append(work, this.boards.head(work), Producer.source("session-projector"),
                List.of(new NewEntry(MemoryId.SESSION_VIEW, "SessionView", "{}")));
        this.boards.append(work, this.boards.head(work), Producer.source("coordinator"), List.of(this.codec.entry(
                MemoryId.RUN_STATUS, new RunState(RunStatus.RUNNING, null, null, List.of("product:billing"), 1, 2, 7,
                        1))));
        MemoryContext context = this.contexts.createWithId(new ContextId("product:billing"));
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 1,
                new EntryRef(new WorkId("REQ-0"), 4)));
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:human", 2));
        MemoryContext stored = this.contexts.save(context);
        this.propositions.save(Proposition.stated(new ContextId("product:billing"), "currency", "Invoices are in EUR",
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null, "human:human", Instant.parse("2026-11-23T12:00:00Z")));
        MockMvc mvc = mvc(this.store, "", new SimpleMeterRegistry());

        JsonNode runs = body(mvc.perform(get("/api/admin/runs")).andExpect(status().isOk()));
        JsonNode contextView = body(mvc.perform(get("/api/admin/contexts/product:billing")).andExpect(status().isOk()));

        JsonNode memory = runs.get(0).get("memory");
        assertThat(memory.get("scope").get("tenant").asString()).isEqualTo("acme");
        assertThat(memory.get("scope").get("factory").asString()).isEqualTo("factory");
        assertThat(memory.get("scope").get("project").asString()).isEqualTo("Billing");
        assertThat(memory.get("scope").get("repository").asString()).isEqualTo("https://github.com/acme/billing");
        assertThat(memory.get("sessionGeneration").asLong()).as("the newest projection's sequence").isEqualTo(3);
        assertThat(runs.get(1).get("memory").get("scope").get("repository").isNull())
                .as("a repository the run may not read is not named").isTrue();
        assertThat(runs.get(1).get("memory").get("sessionGeneration").isNull()).isTrue();
        assertThat(memory.get("longTerm").get(0).get("propositions").get(0).get("authority").asString())
                .isEqualTo("human-answer");
        assertThat(memory.get("longTerm").get(0).get("propositions").get(0).get("status").asString())
                .isEqualTo("active");
        assertThat(contextView.get("version").asString()).isEqualTo(stored.version());
        assertThat(contextView.get("entries")).extracting(node -> node.get("origin").isNull() ? null
                : node.get("origin").asString()).containsExactly("REQ-0#4", null);
    }

    @Test
    void theSessionTakesInEachContextItsBoardEntriesCameFromOnce() throws Exception {
        WorkId work = new WorkId("billing");
        this.store.open(work, Instant.parse("2026-11-23T12:00:00Z"));
        this.boards.append(work, 0, Producer.source("coordinator"), List.of(this.codec.entry(MemoryId.RUN_STATUS,
                new RunState(RunStatus.RUNNING, null, null, List.of("product:billing"), 1, 2, 7, 1))));
        this.boards.append(work, this.boards.head(work), Producer.source("context:product:billing"),
                List.of(this.codec.entry(MemoryId.PRIOR_QA, "90 days")));
        this.boards.append(work, this.boards.head(work), Producer.source("context:product:tax"),
                List.of(this.codec.entry(MemoryId.PRIOR_QA, "VAT included"), this.codec.entry(MemoryId.PRIOR_QA, "EUR")));
        MockMvc mvc = mvc(this.store, "", new SimpleMeterRegistry());

        JsonNode memory = body(mvc.perform(get("/api/admin/runs")).andExpect(status().isOk())).get(0).get("memory");

        assertThat(memory.get("tokensSpent").asLong()).isEqualTo(7);
        assertThat(memory.get("contexts")).extracting(node -> node.get("id").asString())
                .containsExactly("product:billing", "product:tax");
    }

    @Test
    void aTokenIsRequiredWhenOneIsSet() throws Exception {
        MockMvc open = mvc(this.store, "", new SimpleMeterRegistry());
        MockMvc gated = mvc(this.store, "secret", new SimpleMeterRegistry());

        open.perform(get("/api/admin/runs")).andExpect(status().isOk());
        gated.perform(get("/api/admin/runs")).andExpect(status().isUnauthorized());
        gated.perform(get("/api/admin/runs").header("Authorization", "Basic secret")).andExpect(status().isUnauthorized());
        gated.perform(get("/api/admin/runs").header("Authorization", "Bearer secret")).andExpect(status().isOk());
    }

    private MockMvc mvc(ImprovementStore store, String token, SimpleMeterRegistry meters) {
        MockEnvironment environment = new MockEnvironment();
        if (!token.isEmpty()) {
            environment.setProperty("factory.admin.token", token);
        }
        return MockMvcBuilders.standaloneSetup(new AdminController(store, environment, meters, this.boards,
                this.contexts, this.propositions, this.codec, preview(), new MemoryScope("acme", "factory", "Billing",
                        null)))
                .setControllerAdvice(new AdminConfig.MissingPass())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
                .addFilters(new AdminTokenFilter(environment))
                .build();
    }

    private static LocalChanges preview() {
        return new LocalChanges() {

            @Override
            public LocalChanges.Prepared prepare(String work, String agent, List<FileEdit> edits) {
                return LocalChanges.Prepared.none();
            }

            @Override
            public String preview(List<FileEdit> edits) {
                return edits.isEmpty() ? null : "--- a/agents/readiness/system.md";
            }
        };
    }

    private JsonNode body(org.springframework.test.web.servlet.ResultActions actions) throws Exception {
        MvcResult result = actions.andReturn();
        return this.json.readTree(result.getResponse().getContentAsString());
    }
}
