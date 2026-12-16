package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.readiness.RequirementsOutcome;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotice;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The catalog pack's review rule, run through the graph: a draft that names requirements the request
 * repeats or contradicts holds the run for a person, and one that names none goes on to design.
 */
class CatalogOverlapTest {

    private static final WorkId WORK = new WorkId("6f0d3a52-3c1e-4c55-9d8f-2b7c1e7a9f10");

    private static final String LINK_BASE = "https://hitl.example.test/r";

    private static final CatalogDraft OVERLAPS = new CatalogDraft(List.of(), List.of(new CatalogDraft.Overlap(
            "REQ-004", CatalogDraft.Kind.CONFLICT, "Gift cards never expire.", "Gift card expiry",
            "requirements/gift-cards.json")));

    private static final CatalogDraft WRITTEN = new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1",
            "X happens")), List.of());

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-12T09:00:00Z"), ZoneOffset.UTC);

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final SecureRequestTokens tokens = new SecureRequestTokens();

    private final List<HumanNotice> opened = new ArrayList<>();

    private final HumanNotifier notifier = new HumanNotifier() {
        @Override
        public void opened(HumanNotice notice) {
            CatalogOverlapTest.this.opened.add(notice);
        }

        @Override
        public void decided(HumanNotice notice) {
        }

        @Override
        public boolean onStatusTopic(List<String> inboxes) {
            return false;
        }
    };

    private final Deque<CatalogDraft> drafts = new ArrayDeque<>();

    private final Deque<StepFailure> failures = new ArrayDeque<>();

    private final List<String> notes = new ArrayList<>();

    private final Map<AgentId, Integer> calls = new HashMap<>();

    @Test
    void aDraftThatNamesAnOverlapWaitsForAPersonToReviewIt() {
        this.drafts.add(OVERLAPS);

        RunResult result = driver().run(RunRequest.of(WORK));

        assertThat(result.status()).isEqualTo(RunStatus.WAITING);
        assertThat(result.state().reason()).isEqualTo("awaiting-approval");
        assertThat(result.state().step()).isEqualTo("requirements.catalog#1");
        HumanRequest request = board().humanRequests().getFirst();
        assertThat(request.kind()).isEqualTo("review");
        assertThat(request.rule()).isEqualTo("output");
        assertThat(request.agent()).isEqualTo("requirements.catalog");
        assertThat(request.outcomes()).containsExactly("approve", "needs-info", "reject");
        assertThat(request.contentHtml()).contains("repeats or contradicts")
                .contains("It wrote nothing for those behaviors, and it changed none of these requirements")
                .contains("<tr><th>requirement</th><th>kind</th><th>request</th><th>title</th><th>file</th></tr>")
                .contains("<tr><td>REQ-004</td><td>CONFLICT</td><td>Gift cards never expire.</td>"
                        + "<td>Gift card expiry</td><td>requirements/gift-cards.json</td></tr>")
                .contains("as new requirements:</p>\n<p>(none)</p>");
        assertThat(this.calls).doesNotContainKey(AgentId.DESIGN_COMPONENTS);
    }

    @Test
    void aRefusedCatalogTellsThePersonWhyAndTheirNoteIsWhatTheNextTryReads() {
        String why = "REQ-001 was not in the catalog when this step began, which held no requirement; an overlap "
                + "names a requirement list_requirements showed before anything was written";
        this.failures.add(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, why));
        this.failures.add(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, why));
        this.drafts.add(WRITTEN);

        RunResult held = driver().run(RunRequest.of(WORK));

        assertThat(held.status()).isEqualTo(RunStatus.WAITING);
        assertThat(held.state().reason()).isEqualTo("awaiting-decision");
        HumanRequest request = board().humanRequests().getFirst();
        assertThat(request.kind()).isEqualTo("failure");
        assertThat(request.reason()).isEqualTo(why);
        assertThat(request.tries()).isEqualTo(2);
        assertThat(request.contentHtml()).contains("Its last try failed for this reason:</p>\n<p>" + why + "</p>")
                .contains("it reads your note on its next try");

        decide("needs-info", "The catalog holds no requirement yet; write each behavior as a new requirement");
        RunResult done = driver().run(RunRequest.of(WORK));

        assertThat(done.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.notes).containsExactly("",
                "The catalog holds no requirement yet; write each behavior as a new requirement");
    }

    @Test
    void approvingKeepsTheCatalogAsItIsAndTheRunGoesOnToDesign() {
        this.drafts.add(OVERLAPS);
        driver().run(RunRequest.of(WORK));

        assertThat(decide("approve", "")).isInstanceOf(HumanDesk.Decided.Recorded.class);
        RunResult result = driver().run(RunRequest.of(WORK));

        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.calls).containsEntry(AgentId.REQUIREMENTS_CATALOG, 1).containsEntry(AgentId.DESIGN_COMPONENTS,
                1);
        assertThat(board().requirements()).contains("Must do X. AC-1: X happens.");
    }

    @Test
    void needsInfoRunsTheCatalogAgainWithThePersonsNote() {
        this.drafts.add(OVERLAPS);
        this.drafts.add(WRITTEN);
        driver().run(RunRequest.of(WORK));

        decide("needs-info", "REQ-004 stands; record the refund rule instead");
        RunResult result = driver().run(RunRequest.of(WORK));

        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.notes).containsExactly("", "REQ-004 stands; record the refund rule instead");
        assertThat(board().humanRequests()).as("the second draft repeats nothing").hasSize(1);
        assertThat(board().reruns(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1))).isEqualTo(1);
    }

    @Test
    void aDraftThatNamesNoOverlapGoesStraightOnToDesign() {
        this.drafts.add(WRITTEN);

        RunResult result = driver().run(RunRequest.of(WORK));

        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(board().humanRequests()).isEmpty();
        assertThat(this.opened).isEmpty();
    }

    private HumanDesk.Decided decide(String outcome, String note) {
        String token = this.opened.getLast().link().substring(LINK_BASE.length() + 1);
        return new HumanDesk(this.memory, this.codec, this.tokens, this.notifier, RunObserver.none(), this.clock,
                LINK_BASE).decide(token, new HumanDesk.Submission("key-" + outcome, "print-" + outcome, outcome, note,
                        "{\"outcome\":\"" + outcome + "\"}"));
    }

    private RunBoard board() {
        return new RunBoard(this.memory, this.codec, WORK);
    }

    private RunDriver driver() {
        if (this.memory.history(WORK).isEmpty()) {
            this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                    List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Must do X. AC-1: X happens.")));
        }
        StepRunner runner = new StepRunner(error -> error instanceof StepFailureException step ? step.failure()
                : new StepFailure.Fatal("unexpected", error.getClass().getSimpleName()), RetryPolicy.defaults(),
                this.clock, pause -> {
                });
        HumanGate gate = new HumanGate(HumanRulebook.of(
                new ClasspathAgentPackLoader(new DefaultResourceLoader()).load().stream()
                        .filter(pack -> pack.id().equals(AgentId.REQUIREMENTS_CATALOG)).toList()),
                this.tokens, new HumanLinks(this.memory, this.codec), this.notifier, this.clock, LINK_BASE);
        return new GraphRunDriver(catalog(), this.memory, this.codec, runner, RunLimits.defaults(), this.clock,
                RunObserver.none(), RunMemory.none(), work -> {
                }, new PromptScreen(), RunNotice.none(), RunArchive.none(), new KillSwitch(false), gate,
                RequirementsOutcome.none(), SessionRepositories.NONE);
    }

    private AgentCatalog catalog() {
        Map<AgentId, Agent<?, ?>> agents = new HashMap<>();
        agents.put(AgentId.READINESS, agent(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class,
                session -> new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "cited")));
        agents.put(AgentId.REQUIREMENTS_CATALOG, agent(AgentId.REQUIREMENTS_CATALOG, RequirementsDocument.class,
                CatalogDraft.class, session -> {
                    String note = session.attempt().retryNote();
                    if (note == null || !note.startsWith("Your previous")) {
                        this.notes.add(note == null ? "" : note);
                    }
                    StepFailure failure = this.failures.pollFirst();
                    if (failure != null) {
                        throw new StepFailureException(failure);
                    }
                    return this.drafts.removeFirst();
                }));
        agents.put(AgentId.DESIGN_COMPONENTS, agent(AgentId.DESIGN_COMPONENTS, RequirementsDocument.class,
                ComponentDraft.class, session -> ComponentDraft.named("one component", "ledger")));
        agents.put(AgentId.DESIGN_RISKS, agent(AgentId.DESIGN_RISKS, RequirementsDocument.class, RiskList.class,
                session -> new RiskList(List.of("scope"))));
        agents.put(AgentId.DESIGN_TASK_PLAN, agent(AgentId.DESIGN_TASK_PLAN, RequirementsAndDraft.class,
                TaskPlan.class, session -> new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "do the work")))));
        agents.put(AgentId.TRACEABILITY, agent(AgentId.TRACEABILITY, RequirementsAndDraft.class,
                TraceabilityReport.class, session -> new TraceabilityReport(List.of("AC-1"))));
        agents.put(AgentId.DESIGN_TECHNICAL, agent(AgentId.DESIGN_TECHNICAL, RequirementsAndDraft.class,
                TechnicalDesign.class, session -> new TechnicalDesign(List.of(new TechnicalDesign.Requirement(
                        "Charge", "As a service, I want the charge recorded, so that the ledger matches.",
                        "a charge is accepted", "it is stored", "the charge is recorded")),
                        "Record the charge with the build already there.")));
        return new AgentCatalog() {
            @Override
            @SuppressWarnings("unchecked")
            public <I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType) {
                return (Agent<I, O>) agents.get(id);
            }

            @Override
            public Set<AgentId> registered() {
                return agents.keySet();
            }
        };
    }

    private <I, O> Agent<I, O> agent(AgentId id, Class<I> inputType, Class<O> outputType,
            java.util.function.Function<AgentSession, O> reply) {
        return new Agent<>() {
            @Override
            public AgentId id() {
                return id;
            }

            @Override
            public Class<I> inputType() {
                return inputType;
            }

            @Override
            public Class<O> outputType() {
                return outputType;
            }

            @Override
            public O run(I input, AgentSession session) {
                CatalogOverlapTest.this.calls.merge(id, 1, Integer::sum);
                return reply.apply(session);
            }
        };
    }
}
