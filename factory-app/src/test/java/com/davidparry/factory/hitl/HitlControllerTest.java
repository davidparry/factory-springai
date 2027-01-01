package com.davidparry.factory.hitl;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.MutableClock;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The page's API: one request per link, read without writing, answered once, with problem details. */
class HitlControllerTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final String LINK_BASE = "https://hitl.example.test/r";

    private static final String PROCEED = "{\"outcome\":\"proceed\"}";

    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-30T09:00:00Z"));

    private final MemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final MemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    private final SecureRequestTokens tokens = new SecureRequestTokens();

    private final JsonMapper json = JsonMapper.builder().build();

    private final List<String> ran = new ArrayList<>();

    private final HumanDesk desk = new HumanDesk(this.memory, this.codec, this.tokens, HumanNotifier.none(),
            RunObserver.none(), this.clock, LINK_BASE);

    private Executor executor = Runnable::run;

    private boolean driveFails;

    private final ApprovalResumeCoordinator resumes = new ApprovalResumeCoordinator(this.memory, this.codec,
            PassLocks.none(), driver(), command -> this.executor.execute(command));

    @Test
    void openingARequestShowsItsPageAndFormAndWritesNothing() throws Exception {
        String token = waiting();
        long head = this.memory.head(WORK);

        JsonNode view = body(mvc().perform(get("/api/hitl/request").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("X-Robots-Tag", "noindex"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff")));

        assertThat(view.path("status").asString()).isEqualTo("open");
        assertThat(view.path("kind").asString()).isEqualTo("failure");
        assertThat(view.path("title").asString()).isEqualTo("Decide how design.components goes on");
        assertThat(view.path("contentHtml").asString())
                .isEqualTo("<p>Step <strong>design.components#1</strong> failed: schema-invalid.</p>\n");
        assertThat(view.path("schema").path("properties").path("outcome").path("enum").toString())
                .isEqualTo("[\"proceed\",\"needs-info\",\"reject\"]");
        assertThat(view.path("ui").path("outcome").path("ui:widget").asString()).isEqualTo("hidden");
        assertThat(view.path("outcomes").toString()).isEqualTo("[\"proceed\",\"needs-info\",\"reject\"]");
        assertThat(view.path("expiresAt").asString()).isEqualTo("2026-12-03T09:00:00Z");
        assertThat(view.has("decision")).isFalse();
        assertThat(this.memory.head(WORK)).isEqualTo(head);
    }

    @Test
    void everyUnknownOrMalformedLinkGetsTheSameNotFound() throws Exception {
        waiting();
        MockMvc mvc = mvc();
        List<MockHttpServletRequestBuilder> asks = List.of(get("/api/hitl/request"),
                get("/api/hitl/request").header("Authorization", "Bearer not-a-guid"),
                get("/api/hitl/request").header("Authorization", "Basic abc"),
                get("/api/hitl/request").header("Authorization", "Bearer " + this.tokens.issue().token()));

        for (MockHttpServletRequestBuilder ask : asks) {
            JsonNode problem = body(mvc.perform(ask).andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(header().string("Cache-Control", "no-store")));
            assertThat(problem.path("code").asString()).isEqualTo("not-found");
            assertThat(problem.path("detail").asString()).isEqualTo("No request opens with this link");
        }
    }

    @Test
    void anAnswerIsRecordedOnceAndTheRunGoesOn() throws Exception {
        String token = waiting();
        MockMvc mvc = mvc();

        JsonNode accepted = body(mvc.perform(answer(token, "key-1", PROCEED)).andExpect(status().isAccepted()));
        JsonNode replayed = body(mvc.perform(answer(token, "key-1", PROCEED)).andExpect(status().isOk()));
        JsonNode reused = body(mvc.perform(answer(token, "key-1", "{\"outcome\":\"reject\"}"))
                .andExpect(status().isUnprocessableContent()));
        JsonNode answered = body(mvc.perform(answer(token, "key-2", PROCEED)).andExpect(status().isConflict()));
        JsonNode reread = body(mvc.perform(get("/api/hitl/request").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()));

        assertThat(accepted.path("status").asString()).isEqualTo("answered");
        assertThat(accepted.path("decision").path("outcome").asString()).isEqualTo("proceed");
        assertThat(accepted.path("decision").path("answer").toString()).isEqualTo(PROCEED);
        assertThat(replayed.path("decision")).isEqualTo(accepted.path("decision"));
        assertThat(reused.path("code").asString()).isEqualTo("key-reused");
        assertThat(answered.path("code").asString()).isEqualTo("answered");
        assertThat(reread.path("status").asString()).isEqualTo("answered");
        assertThat(reread.path("decision").path("decidedAt").asString()).isEqualTo("2026-11-30T09:00:00Z");
        assertThat(this.ran).containsExactly("REQ-1");
    }

    @Test
    void anAnswerOutsideTheFormNamesEachFieldAtFault() throws Exception {
        String token = waiting();

        JsonNode invalid = body(mvc().perform(answer(token, "key-1", "{\"outcome\":\"needs-info\",\"extra\":true}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)));
        JsonNode notJson = body(mvc().perform(answer(token, "key-2", "outcome=proceed"))
                .andExpect(status().isUnprocessableContent()));

        assertThat(invalid.path("code").asString()).isEqualTo("invalid");
        assertThat(invalid.path("errors").findValuesAsString("pointer")).containsExactlyInAnyOrder("", "/comment");
        assertThat(notJson.path("errors").get(0).path("message").asString()).isEqualTo("the answer is not JSON");
        assertThat(this.ran).isEmpty();
    }

    @Test
    void anAnswerNeedsAnIdempotencyKeyAndAKnownLinkAndAFewKilobytesAtMost() throws Exception {
        String token = waiting();
        MockMvc mvc = mvc();

        JsonNode noKey = body(mvc.perform(post("/api/hitl/request/answer").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(PROCEED)).andExpect(status().isBadRequest()));
        mvc.perform(answer(token, "key with spaces", PROCEED)).andExpect(status().isBadRequest());
        mvc.perform(answer(token, "k".repeat(256), PROCEED)).andExpect(status().isBadRequest());
        mvc.perform(answer("00000000-0000-4000-8000-000000000000", "key-1", PROCEED)).andExpect(status().isNotFound());
        JsonNode tooLarge = body(mvc.perform(answer(token, "key-1", "{\"outcome\":\"proceed\",\"comment\":\""
                + "x".repeat(HitlController.MAX_BODY) + "\"}")).andExpect(status().isContentTooLarge()));

        assertThat(noKey.path("code").asString()).isEqualTo("idempotency-key");
        assertThat(tooLarge.path("code").asString()).isEqualTo("too-large");
        assertThat(this.ran).isEmpty();
    }

    @Test
    void anExpiredRequestIsGone() throws Exception {
        String expiring = waiting();
        this.clock.advance(Duration.ofHours(72));

        JsonNode gone = body(mvc().perform(answer(expiring, "key-1", PROCEED)).andExpect(status().isGone()));
        JsonNode goneInvalid = body(mvc().perform(answer(expiring, "key-2", "{}")).andExpect(status().isGone()));
        JsonNode read = body(mvc().perform(get("/api/hitl/request").header("Authorization", "Bearer " + expiring))
                .andExpect(status().isOk()));

        assertThat(gone.path("code").asString()).isEqualTo("expired");
        assertThat(goneInvalid.path("code").asString()).isEqualTo("expired");
        assertThat(read.path("status").asString()).isEqualTo("expired");
        assertThat(this.ran).isEmpty();
    }

    @Test
    void aRequestOfARunThatEndedIsClosed() throws Exception {
        String token = waiting();
        RunBoard board = new RunBoard(this.memory, this.codec, WORK);
        RunState state = board.state().orElseThrow();
        board.record(new RunState(RunStatus.TERMINATED, "kill-switch", state.step(), state.contexts(),
                state.startedAtMillis(), this.clock.millis(), 0, 0));

        JsonNode closed = body(mvc().perform(answer(token, "key-1", PROCEED)).andExpect(status().isConflict()));

        assertThat(closed.path("code").asString()).isEqualTo("closed");
        assertThat(this.ran).isEmpty();
    }

    @Test
    void aRecordedAnswerIsRecoveredAfterExecutorRejectionAndRestart() throws Exception {
        String token = waiting();
        this.executor = command -> {
            throw new RejectedExecutionException("shutting down");
        };

        mvc().perform(answer(token, "key-1", PROCEED)).andExpect(status().isAccepted());

        assertThat(this.desk.find(token).orElseThrow().decision()).isPresent();
        assertThat(this.ran).isEmpty();

        ApprovalResumeCoordinator restarted = new ApprovalResumeCoordinator(this.memory, this.codec,
                PassLocks.none(), driver(), Runnable::run);
        restarted.retryPending();
        restarted.retryPending();

        assertThat(this.ran).containsExactly("REQ-1");
    }

    @Test
    void aReplayWakesTheRecordedAnswerAfterATemporaryFailure() throws Exception {
        String token = waiting();
        this.driveFails = true;

        mvc().perform(answer(token, "key-1", PROCEED)).andExpect(status().isAccepted());

        assertThat(this.desk.find(token).orElseThrow().decision()).isPresent();
        assertThat(this.ran).containsExactly("REQ-1");

        this.driveFails = false;
        mvc().perform(answer(token, "key-1", PROCEED)).andExpect(status().isOk());
        mvc().perform(answer(token, "key-1", PROCEED)).andExpect(status().isOk());
        assertThat(this.ran).containsExactly("REQ-1", "REQ-1");
    }

    @Test
    void anAnswerTheDeskRefusesLosesOrCannotRecordYetIsAProblem() throws Exception {
        String token = waiting();
        HumanDesk.Found found = this.desk.find(token).orElseThrow();
        HumanDesk racing = spy(this.desk);
        doReturn(new HumanDesk.Decided.Refused(found, "outcome"), new HumanDesk.Decided.NotFound(),
                new HumanDesk.Decided.Busy()).when(racing).decide(any(), any());
        MockMvc mvc = mvc(racing);

        JsonNode refused = body(mvc.perform(answer(token, "key-1", PROCEED))
                .andExpect(status().isUnprocessableContent()));
        JsonNode lost = body(mvc.perform(answer(token, "key-2", PROCEED)).andExpect(status().isNotFound()));
        JsonNode busy = body(mvc.perform(answer(token, "key-3", PROCEED)).andExpect(status().isConflict()));

        assertThat(refused.path("errors").get(0).path("pointer").asString()).isEqualTo("/outcome");
        assertThat(lost.path("code").asString()).isEqualTo("not-found");
        assertThat(busy.path("code").asString()).isEqualTo("in-flight");
        assertThat(this.ran).isEmpty();
    }

    @Test
    void anAnswerSentWithoutItsLengthIsStillCutAtTheLimit() throws Exception {
        String token = waiting();
        MockHttpServletRequest sent = new MockHttpServletRequest("POST", "/api/hitl/request/answer");
        sent.setContent(("{\"outcome\":\"proceed\",\"comment\":\"" + "x".repeat(HitlController.MAX_BODY) + "\"}")
                .getBytes(StandardCharsets.UTF_8));
        HttpServletRequest unsized = new HttpServletRequestWrapper(sent) {

            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };

        ResponseEntity<?> reply = controller(this.desk).answer("Bearer " + token, "key-1", unsized);

        assertThat(reply.getStatusCode()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
        assertThat(this.desk.find(token).orElseThrow().decision()).isEmpty();
    }

    @Test
    void aMalformedRequestIsAProblemWithoutItsCause() {
        ResponseEntity<ProblemDetail> rejected = new HitlApiConfig.Problems()
                .rejected(new IllegalArgumentException("secret detail"));

        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().getProperties()).containsEntry("code", "bad-request");
        assertThat(rejected.getBody().getDetail()).isEqualTo("The request is malformed");
    }

    /** Opens a failure request on {@link #WORK}, as a run's pass would, and returns its link's token. */
    private String waiting() {
        String markdown = "Step **{{step}}** failed: {{reason}}.";
        AnswerForm form = AnswerForm.of(List.of("proceed", "needs-info", "reject"), null, null, null);
        AskRule rule = new AskRule(1, new AskCondition.Failed(), new HumanPage(markdown, MarkdownPage.compile(markdown),
                AskKind.FAILURE.outcomes(), form.schema(), form.ui()), List.of());
        HumanGate gate = new HumanGate(HumanRulebook.of(Map.of(AgentId.DESIGN_COMPONENTS, new HumanRules(List.of(rule),
                List.of("team"), null, 2))), this.tokens, new HumanLinks(this.memory, this.codec),
                HumanNotifier.none(), this.clock, LINK_BASE);
        RunBoard board = new RunBoard(this.memory, this.codec, WORK);
        HumanGate.Stop stop = gate.failed(board, AgentId.DESIGN_COMPONENTS, StepKey.of(AgentId.DESIGN_COMPONENTS, 1),
                "schema-invalid").orElseThrow();
        board.record(new RunState(RunStatus.WAITING, stop.reason(), stop.step(), List.of(), this.clock.millis(),
                this.clock.millis(), 0, 0));
        return stop.issued().get("").token();
    }

    private static MockHttpServletRequestBuilder answer(String token, String key, String body) {
        return post("/api/hitl/request/answer").header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockMvc mvc() {
        return mvc(this.desk);
    }

    private MockMvc mvc(HumanDesk desk) {
        return MockMvcBuilders
                .standaloneSetup(controller(desk))
                .setControllerAdvice(new HitlApiConfig.Problems())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder()))
                .addFilters(new HitlHeaders())
                .build();
    }

    private HitlController controller(HumanDesk desk) {
        return new HitlController(desk, new AnswerReader(), this.resumes, this.json);
    }

    /** Completes every successful pass at once, recording the same outcome as the real driver. */
    private RunDriver driver() {
        return request -> {
            this.ran.add(request.work().value());
            if (this.driveFails) {
                throw new IllegalStateException("the run could not go on");
            }
            RunState finished = new RunState(RunStatus.COMPLETED, null, null, List.of(), this.clock.millis(),
                    this.clock.millis(), 0, 0);
            new RunBoard(this.memory, this.codec, request.work()).record(finished);
            return new RunResult(finished, 0);
        };
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}
