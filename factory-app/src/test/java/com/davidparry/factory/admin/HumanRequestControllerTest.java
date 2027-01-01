package com.davidparry.factory.admin;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.human.AnswerForm;
import com.davidparry.factory.adapter.human.AnswerReader;
import com.davidparry.factory.adapter.human.ApprovalResumeCoordinator;
import com.davidparry.factory.adapter.human.MarkdownPage;
import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotice;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;

/** The admin work page's view of a run's requests, and a new link for an open one. */
class HumanRequestControllerTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-30T09:00:00Z"));

    private final MemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final MemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    private final SecureRequestTokens tokens = new SecureRequestTokens();

    private final List<HumanNotice> sent = new ArrayList<>();

    private final List<RunRequest> resumed = new ArrayList<>();

    private final RunDriver runs = request -> {
        this.resumed.add(request);
        long now = this.clock.millis();
        RunState finished = new RunState(RunStatus.COMPLETED, null, null, List.of(), now, now, 0, 0);
        new RunBoard(this.memory, this.codec, request.work()).record(finished);
        return new RunResult(finished, 0);
    };

    private Executor executor = Runnable::run;

    private final ApprovalResumeCoordinator resumes = new ApprovalResumeCoordinator(this.memory, this.codec,
            PassLocks.none(), this.runs, command -> this.executor.execute(command));

    private final JsonMapper json = JsonMapper.builder().build();

    private final HumanNotifier notifier = new HumanNotifier() {
        @Override
        public void opened(HumanNotice notice) {
            HumanRequestControllerTest.this.sent.add(notice);
        }

        @Override
        public void decided(HumanNotice notice) {
        }

        @Override
        public boolean onStatusTopic(List<String> inboxes) {
            return false;
        }

        @Override
        public List<String> recipients(List<String> inboxes) {
            return inboxes;
        }
    };

    private final HumanDesk desk = new HumanDesk(this.memory, this.codec, this.tokens, this.notifier,
            RunObserver.none(), this.clock, "https://hitl.example.test/r");

    @Test
    void theWorkPageListsTheQuestionAndHowItsNoticesWent() throws Exception {
        HumanGate.Stop stop = waiting();
        new HumanLinks(this.memory, this.codec).delivered(HumanLinks.work(stop.issued().get("team").hash()),
                new HumanDelivery("team", "slack", "opened", "failed", 3, "http-429", this.clock.millis()));

        JsonNode requests = body(mvc("").perform(get("/api/admin/works/REQ-1/human-requests"))
                .andExpect(status().isOk()));

        JsonNode request = requests.get(0);
        assertThat(requests.size()).isEqualTo(1);
        assertThat(request.path("id").asString()).isEqualTo(stop.request().id());
        assertThat(request.path("status").asString()).isEqualTo("open");
        assertThat(request.path("rule").asString()).isEqualTo("failed");
        assertThat(request.path("reason").asString()).isEqualTo("schema-invalid");
        assertThat(request.path("inboxes").toString()).isEqualTo("[\"team\"]");
        assertThat(request.path("outcome").isNull()).isTrue();
        assertThat(request.path("decidedBy").isNull()).isTrue();
        assertThat(request.path("question").asString()).contains("Step design.components#1 failed.");
        assertThat(request.path("response").isNull()).isTrue();
        assertThat(request.path("deliveries").get(0).path("error").asString()).isEqualTo("http-429");
        assertThat(request.path("deliveries").get(0).path("attempts").asInt()).isEqualTo(3);
    }

    @Test
    void aDecidedRequestShowsItsOutcomeWhenAndTheInboxWhoseLinkItCameThrough() throws Exception {
        HumanGate.Stop stop = waiting();
        this.clock.advance(Duration.ofMinutes(5));
        assertThat(this.desk.decide(token(stop),
                new HumanDesk.Submission("decide-1", "proceed-once", "proceed", "", "{}")))
            .isInstanceOf(HumanDesk.Decided.Recorded.class);

        JsonNode request = body(mvc("").perform(get("/api/admin/works/REQ-1/human-requests"))
                .andExpect(status().isOk())).get(0);

        assertThat(request.path("status").asString()).isEqualTo("answered");
        assertThat(request.path("outcome").asString()).isEqualTo("proceed");
        assertThat(request.path("decidedAt").asString()).isEqualTo("2026-11-30T09:05:00Z");
        assertThat(request.path("decidedBy").asString()).isEqualTo("inbox:team");
        assertThat(request.path("response").asString()).isEmpty();
    }

    @Test
    void anAnswerRecordsTheNoteAndRunsTheStepAgain() throws Exception {
        HumanGate.Stop stop = waiting();
        String body = "{\"outcome\":\"needs-info\",\"comment\":\"https://github.com/acme/ledger\"}";

        JsonNode recorded = this.json.readTree(mvc("").perform(post("/api/admin/works/REQ-1/human-requests/"
                + stop.request().id() + "/answer").header("Idempotency-Key", "answer-1")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());

        assertThat(recorded.path("status").asString()).isEqualTo("answered");
        assertThat(recorded.path("outcome").asString()).isEqualTo("needs-info");
        assertThat(recorded.path("decidedBy").asString()).as("an answer while the API is open").isEqualTo("person:local");
        assertThat(recorded.path("response").asString()).isEqualTo("https://github.com/acme/ledger");
        assertThat(recorded.path("question").asString()).contains("design.components#1");
        assertThat(this.resumed).singleElement().satisfies(request -> assertThat(request.work()).isEqualTo(WORK));
        mvc("").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer")
                .header("Idempotency-Key", "answer-1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        assertThat(this.resumed).hasSize(1);
        mvc("").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        mvc("").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer")
                .header("Idempotency-Key", "answer-2").contentType(MediaType.APPLICATION_JSON)
                .content("{\"outcome\":\"needs-info\"}")).andExpect(status().isUnprocessableContent());
        mvc("").perform(post("/api/admin/works/REQ-1/human-requests/nope/answer").header("Idempotency-Key", "answer-3")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        mvc("").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer")
                .header("Idempotency-Key", "answer-4").contentType(MediaType.APPLICATION_JSON)
                .content("{\"outcome\":\"reject\",\"comment\":\"stop\"}")).andExpect(status().isConflict());
        mvc("").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer")
                .header("Idempotency-Key", "answer-1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"outcome\":\"reject\",\"comment\":\"stop\"}")).andExpect(status().isUnprocessableContent());
    }

    @Test
    void anIdempotencyKeyThatIsNotVisibleTextOrIsTooLongIsRefused() throws Exception {
        HumanGate.Stop stop = waiting();
        String answer = "/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer";
        String body = "{\"outcome\":\"proceed\"}";

        mvc("").perform(post(answer).header("Idempotency-Key", "answer 1").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isBadRequest());
        mvc("").perform(post(answer).header("Idempotency-Key", "k".repeat(256)).contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isBadRequest());
        assertThat(this.resumed).isEmpty();
        mvc("").perform(post(answer).header("Idempotency-Key", "k".repeat(255)).contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isAccepted());
    }

    @Test
    void aFreeFormNoteLeavesTheRequirementBlockerOpenForAReplacement() throws Exception {
        var board = new RunBoard(this.memory, this.codec, WORK);
        var outcomes = List.of("needs-info", "reject");
        var form = AnswerForm.of(outcomes, null, null, null);
        long now = this.clock.millis();
        var request = new HumanRequest("blocked", "development.implement", "development.implement#1", "review",
                "output", 1, "", 0, 1, "Requirement blocked", "<p>Replace the criteria.</p>", form.schema(),
                form.ui(), outcomes, List.of(), now, now + 60_000);
        board.record(request, List.of());
        board.record(new RunState(RunStatus.WAITING, request.waitingReason(), request.step(), List.of(), now, now, 0, 0));
        String path = "/api/admin/works/REQ-1/human-requests/blocked/answer";

        JsonNode refused = body(mvc("").perform(post(path).header("Idempotency-Key", "replacement-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"outcome\":\"needs-info\",\"comment\":\"Which currency is accepted?\"}"))
                .andExpect(status().isUnprocessableContent()));
        assertThat(refused.path("detail").asString()).contains("replacement Given/When/Then criteria");
        assertThat(board.decision(request.id())).isEmpty();
        assertThat(this.resumed).isEmpty();

        mvc("").perform(post(path).header("Idempotency-Key", "replacement-1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"outcome\":\"needs-info\",\"comment\":\"Given a EUR charge, when accepted, then store it.\"}"))
                .andExpect(status().isAccepted());
        assertThat(this.resumed).hasSize(1);
        assertThat(board.decision(request.id())).isPresent();
    }

    @Test
    void aRecordedAdminAnswerCanBeResumedWithoutAnotherHttpRequest() throws Exception {
        HumanGate.Stop stop = waiting();
        this.executor = command -> {
            throw new RejectedExecutionException("full");
        };
        String path = "/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer";

        JsonNode recorded = body(mvc("").perform(post(path).header("Idempotency-Key", "answer-1")
                .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"proceed\"}"))
                .andExpect(status().isAccepted()));
        assertThat(recorded.path("status").asString()).isEqualTo("answered");
        assertThat(this.resumed).isEmpty();

        this.executor = Runnable::run;
        this.resumes.retryPending();
        this.resumes.retryPending();
        assertThat(this.resumed).containsExactly(RunRequest.of(WORK));
    }

    @Test
    void aDecisionTheDeskCannotRecordIsReported() {
        HumanGate.Stop stop = waiting();
        HumanDesk.Found found = this.desk.find(token(stop)).orElseThrow();
        HumanDecision decision = new HumanDecision(stop.request().id(), stop.step(), "proceed", "", "{}",
                this.clock.millis(), "k", "f", "inbox:team");
        HumanRequestController controller = new HumanRequestController(this.desk, new AnswerReader(), this.resumes);
        assertThatThrownBy(() -> controller.reply(WORK, "missing", new HumanDesk.Decided.NotFound()))
                .isInstanceOf(AdminController.NotFound.class);
        assertThat(controller.reply(WORK, stop.request().id(), new HumanDesk.Decided.Busy()).getStatusCode().value())
                .isEqualTo(409);
        assertThat(controller.reply(WORK, stop.request().id(), new HumanDesk.Decided.Expired(found)).getStatusCode()
                .value()).isEqualTo(410);
        assertThat(controller.reply(WORK, stop.request().id(), new HumanDesk.Decided.Closed(found)).getStatusCode()
                .value()).isEqualTo(409);
        assertThat(controller.reply(WORK, stop.request().id(), new HumanDesk.Decided.Answered(found)).getStatusCode()
                .value()).isEqualTo(409);
        assertThat(controller.reply(WORK, stop.request().id(), new HumanDesk.Decided.KeyReused(found)).getStatusCode()
                .value()).isEqualTo(422);
        assertThat(controller.reply(WORK, stop.request().id(), new HumanDesk.Decided.Refused(found, "outcome"))
                .getStatusCode().value()).isEqualTo(422);
        assertThat(controller.reply(WORK, stop.request().id(), new HumanDesk.Decided.Replayed(found, decision))
                .getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void newLinksReplaceTheOldOnesEachInboxIsSentItsOwnAndThePersonWhoAskedIsShownTheirs() throws Exception {
        HumanGate.Stop stop = waiting();
        String id = stop.request().id();

        JsonNode link = body(mvc("").perform(post("/api/admin/works/REQ-1/human-requests/" + id + "/link"))
                .andExpect(status().isOk()));

        String token = link.path("link").asString().substring("https://hitl.example.test/r#".length());
        assertThat(link.path("status").asString()).isEqualTo("open");
        assertThat(this.desk.find(token).orElseThrow().holder()).isEqualTo("person:local");
        assertThat(this.desk.find(token(stop))).isEmpty();
        assertThat(this.sent).singleElement().satisfies(notice -> {
            assertThat(notice.inboxes()).containsExactly("team");
            assertThat(notice.link()).isNotEqualTo(link.path("link").asString());
            assertThat(this.desk.find(notice.link().substring("https://hitl.example.test/r#".length()))
                    .orElseThrow().holder()).isEqualTo("inbox:team");
        });
    }

    @Test
    void aPersonsOwnTokenNamesThemOnTheirAnswerAndOnTheLinkTheyAreShown() throws Exception {
        HumanGate.Stop stop = waiting();
        MockMvc alice = mvc(new MockEnvironment().withProperty("factory.admin.people.alice", "alice-token")
                .withProperty("factory.admin.people.bob", "bob-token"));

        JsonNode link = body(alice.perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id()
                + "/link").header("Authorization", "Bearer alice-token")).andExpect(status().isOk()));
        String shown = link.path("link").asString().substring("https://hitl.example.test/r#".length());
        JsonNode recorded = body(alice.perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id()
                + "/answer").header("Authorization", "Bearer bob-token").header("Idempotency-Key", "answer-1")
                .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"proceed\"}"))
                .andExpect(status().isAccepted()));

        assertThat(this.desk.find(shown).orElseThrow().holder()).isEqualTo("person:alice");
        assertThat(recorded.path("decidedBy").asString()).isEqualTo("person:bob");
        alice.perform(get("/api/admin/works/REQ-1/human-requests").header("Authorization", "Bearer carol-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aClosedRequestGetsNoLinkAndAnUnknownOneIsNotFound() throws Exception {
        HumanGate.Stop stop = waiting();
        RunBoard board = new RunBoard(this.memory, this.codec, WORK);
        RunState state = board.state().orElseThrow();
        board.record(new RunState(RunStatus.TERMINATED, "kill-switch", state.step(), state.contexts(),
                state.startedAtMillis(), this.clock.millis(), 0, 0));

        JsonNode link = body(mvc("").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id()
                + "/link")).andExpect(status().isOk()));

        assertThat(link.path("status").asString()).isEqualTo("closed");
        assertThat(link.path("link").isNull()).isTrue();
        mvc("").perform(post("/api/admin/works/REQ-1/human-requests/nope/link")).andExpect(status().isNotFound());
        assertThat(body(mvc("").perform(get("/api/admin/works/REQ-2/human-requests"))).size()).isZero();
    }

    @Test
    void theAdminTokenGuardsBoth() throws Exception {
        HumanGate.Stop stop = waiting();

        mvc("s3cret").perform(get("/api/admin/works/REQ-1/human-requests")).andExpect(status().isUnauthorized());
        mvc("s3cret").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/link"))
                .andExpect(status().isUnauthorized());
        mvc("s3cret").perform(post("/api/admin/works/REQ-1/human-requests/" + stop.request().id() + "/answer")
                .header("Idempotency-Key", "answer-1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"outcome\":\"proceed\"}")).andExpect(status().isUnauthorized());
        mvc("s3cret").perform(get("/api/admin/works/REQ-1/human-requests").header("Authorization", "Bearer s3cret"))
                .andExpect(status().isOk());
    }

    private HumanGate.Stop waiting() {
        String markdown = "Step {{step}} failed.";
        AnswerForm form = AnswerForm.of(List.of("proceed", "needs-info", "reject"), null, null, null);
        AskRule rule = new AskRule(1, new AskCondition.Failed(), new HumanPage(markdown, MarkdownPage.compile(markdown),
                AskKind.FAILURE.outcomes(), form.schema(), form.ui()), List.of());
        HumanGate gate = new HumanGate(HumanRulebook.of(Map.of(AgentId.DESIGN_COMPONENTS, new HumanRules(List.of(rule),
                List.of("team"), null, 2))), this.tokens, new HumanLinks(this.memory, this.codec),
                this.notifier, this.clock, "https://hitl.example.test/r");
        RunBoard board = new RunBoard(this.memory, this.codec, WORK);
        HumanGate.Stop stop = gate.failed(board, AgentId.DESIGN_COMPONENTS, StepKey.of(AgentId.DESIGN_COMPONENTS, 1),
                "schema-invalid").orElseThrow();
        board.record(new RunState(RunStatus.WAITING, stop.reason(), stop.step(), List.of(), this.clock.millis(),
                this.clock.millis(), 0, 0));
        return stop;
    }

    /** The token of the link the request's one inbox was sent. */
    private static String token(HumanGate.Stop stop) {
        return stop.issued().get("team").token();
    }

    private MockMvc mvc(String token) {
        MockEnvironment environment = new MockEnvironment();
        if (!token.isEmpty()) {
            environment.setProperty("factory.admin.token", token);
        }
        return mvc(environment);
    }

    private MockMvc mvc(MockEnvironment environment) {
        return MockMvcBuilders.standaloneSetup(new HumanRequestController(this.desk, new AnswerReader(), this.resumes))
                .setControllerAdvice(new AdminConfig.MissingPass())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(this.json))
                .addFilters(new AdminTokenFilter(environment))
                .build();
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}
