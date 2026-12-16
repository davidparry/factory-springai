package com.davidparry.factory.hitl;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.AgentPlatform;

import com.davidparry.factory.adapter.human.AnswerReader;
import com.davidparry.factory.adapter.pass.HumanDesk;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RequestTokens;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.DesignFailureRules;
import com.davidparry.factory.testsupport.HeldRuns;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static com.davidparry.factory.testsupport.PassReplies.DRAFT;
import static com.davidparry.factory.testsupport.PassReplies.technical;
import static com.davidparry.factory.testsupport.PassReplies.PLAN;
import static com.davidparry.factory.testsupport.PassReplies.REPORT;
import static com.davidparry.factory.testsupport.PassReplies.RISKS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The page's API on a run the design step's failure holds for a person: one request per link, read
 * without writing, answered once, with problem details.
 */
@ScriptedFactoryTest
@TestPropertySource(properties = "factory.hitl.inboxes.team.type=memory")
@Import(DesignFailureRules.class)
class HitlControllerTest {

    private static final String PROCEED = "{\"outcome\":\"proceed\"}";

    @Autowired
    HeldRuns held;

    @Autowired
    Runs runs;

    @Autowired
    HumanDesk desk;

    @Autowired
    RequestTokens tokens;

    @Autowired
    AgentPlatform platform;

    @Autowired
    MutableClock clock;

    @Autowired
    ScriptedModels.Scripts scripts;

    private final JsonMapper json = JsonMapper.builder().build();

    private Executor executor = Runnable::run;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void openingARequestShowsItsPageAndFormAndWritesNothing() throws Exception {
        WorkId work = this.held.waiting();
        String token = this.held.token(work);
        int seen = this.runs.board(work).orElseThrow().size();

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
                .isEqualTo("<p>Step <strong>design.components#1</strong> failed: unauthorized.</p>\n");
        assertThat(view.path("schema").path("properties").path("outcome").path("enum").toString())
                .isEqualTo("[\"proceed\",\"needs-info\",\"reject\"]");
        assertThat(view.path("ui").path("outcome").path("ui:widget").asString()).isEqualTo("hidden");
        assertThat(view.path("outcomes").toString()).isEqualTo("[\"proceed\",\"needs-info\",\"reject\"]");
        assertThat(Instant.parse(view.path("expiresAt").asString()))
                .isEqualTo(Instant.parse(view.path("openedAt").asString()).plus(HumanRules.DEFAULT_EXPIRES));
        assertThat(view.has("decision")).isFalse();
        assertThat(this.runs.board(work).orElseThrow()).hasSize(seen);
    }

    @Test
    void everyUnknownOrMalformedLinkGetsTheSameNotFound() throws Exception {
        this.held.token(this.held.waiting());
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
        WorkId work = this.held.waiting();
        String token = this.held.token(work);
        this.held.design().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        this.held.decision().respondsWith(REPORT);
        String decidedAt = this.clock.instant().toString();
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
        assertThat(reread.path("decision").path("decidedAt").asString()).isEqualTo(decidedAt);
        assertThat(this.runs.state(work)).map(RunState::status).contains(RunStatus.COMPLETED);
    }

    @Test
    void anAnswerOutsideTheFormNamesEachFieldAtFault() throws Exception {
        WorkId work = this.held.waiting();
        String token = this.held.token(work);

        JsonNode invalid = body(mvc().perform(answer(token, "key-1", "{\"outcome\":\"needs-info\",\"extra\":true}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)));
        JsonNode notJson = body(mvc().perform(answer(token, "key-2", "outcome=proceed"))
                .andExpect(status().isUnprocessableContent()));

        assertThat(invalid.path("code").asString()).isEqualTo("invalid");
        assertThat(invalid.path("errors").findValuesAsString("pointer")).containsExactlyInAnyOrder("", "/comment");
        assertThat(notJson.path("errors").get(0).path("message").asString()).isEqualTo("the answer is not JSON");
        assertThat(this.runs.state(work)).map(RunState::status).contains(RunStatus.WAITING);
    }

    @Test
    void anAnswerNeedsAnIdempotencyKeyAndAKnownLinkAndAFewKilobytesAtMost() throws Exception {
        WorkId work = this.held.waiting();
        String token = this.held.token(work);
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
        assertThat(this.runs.state(work)).map(RunState::status).contains(RunStatus.WAITING);
    }

    @Test
    void anExpiredRequestIsGone() throws Exception {
        WorkId work = this.held.waiting();
        String expiring = this.held.token(work);
        this.clock.advance(HumanRules.DEFAULT_EXPIRES);

        JsonNode gone = body(mvc().perform(answer(expiring, "key-1", PROCEED)).andExpect(status().isGone()));
        JsonNode goneInvalid = body(mvc().perform(answer(expiring, "key-2", "{}")).andExpect(status().isGone()));
        JsonNode read = body(mvc().perform(get("/api/hitl/request").header("Authorization", "Bearer " + expiring))
                .andExpect(status().isOk()));

        assertThat(gone.path("code").asString()).isEqualTo("expired");
        assertThat(goneInvalid.path("code").asString()).isEqualTo("expired");
        assertThat(read.path("status").asString()).isEqualTo("expired");
        assertThat(this.runs.state(work)).map(RunState::status).contains(RunStatus.WAITING);
    }

    @Test
    void aRequestOfARunThatEndedIsClosed() throws Exception {
        WorkId work = this.held.waiting();
        String token = this.held.token(work);
        this.platform.getAgentProcess(work.value()).kill();

        JsonNode closed = body(mvc().perform(answer(token, "key-1", PROCEED)).andExpect(status().isConflict()));

        assertThat(closed.path("code").asString()).isEqualTo("closed");
        assertThat(this.runs.state(work)).map(RunState::status).contains(RunStatus.TERMINATED);
    }

    @Test
    void aRecordedAnswerStandsWhenTheRunCannotBeStarted() throws Exception {
        WorkId work = this.held.waiting();
        String token = this.held.token(work);
        this.executor = command -> {
            throw new RejectedExecutionException("shutting down");
        };

        mvc().perform(answer(token, "key-1", PROCEED)).andExpect(status().isAccepted());

        assertThat(this.desk.find(token).orElseThrow().decision()).isPresent();
        assertThat(this.runs.state(work)).map(RunState::status).contains(RunStatus.WAITING);
    }

    @Test
    void aMalformedRequestIsAProblemWithoutItsCause() {
        ResponseEntity<ProblemDetail> rejected = new HitlApiConfig.Problems()
                .rejected(new IllegalArgumentException("secret detail"));

        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().getProperties()).containsEntry("code", "bad-request");
        assertThat(rejected.getBody().getDetail()).isEqualTo("The request is malformed");
    }

    private static MockHttpServletRequestBuilder answer(String token, String key, String body) {
        return post("/api/hitl/request/answer").header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockMvc mvc() {
        return MockMvcBuilders
                .standaloneSetup(new HitlController(this.desk, new AnswerReader(), this.runs,
                        command -> this.executor.execute(command), this.json))
                .setControllerAdvice(new HitlApiConfig.Problems())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder()))
                .addFilters(new HitlHeaders())
                .build();
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}
