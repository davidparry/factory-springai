package com.davidparry.factory.admin;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.SessionIndex;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A requirements session opens and continues by a client id or by the server session id. */
class SessionControllerTest {

    private final MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    private final List<RunRequest> requests = new ArrayList<>();

    private final IntakePump intake = new IntakePump(new InMemoryRunIntake(), this.memory, driver());

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void aStartMayNameTheContextsItsRunPublishesTo() throws Exception {
        mvc("").perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON).content("""
                {"serverSessionId":"REQ-5","text":"Charge the card.","contexts":["factory","billing"],"publishTo":["billing"],"owner":"Ada Lovelace"}
                """)).andExpect(status().isOk());

        assertThat(this.requests).extracting(RunRequest::publishTo)
                .containsExactly(List.of(new ContextId("billing")));
    }

    @Test
    void aStartReturnsTheThreadAndEitherIdReadsAndContinuesIt() throws Exception {
        MockMvc mvc = mvc("");

        JsonNode started = body(mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"clientId":"  web-1 ","serverSessionId":"REQ-1","text":"Charge the card.","contexts":["billing"],"owner":"Ada Lovelace","riskTier":"low"}
                        """)).andExpect(status().isOk()));
        assertThat(started.get("clientId").asString()).isEqualTo("web-1");
        assertThat(started.get("serverSessionId").asString()).isEqualTo("REQ-1");
        assertThat(started.get("status").asString()).isEqualTo("waiting");
        assertThat(started.get("reason").asString()).isEqualTo("awaiting-answers");
        assertThat(started.get("owner").asString()).isEqualTo("Ada Lovelace");
        assertThat(started.get("riskTier").asString()).isEqualTo("low");
        assertThat(texts(started)).containsExactly("Charge the card.", "NEEDS_CLARIFICATION\nunclear");
        assertThat(started.get("interactions").get(1).get("questions").get(0).asString()).isEqualTo("currency");
        assertThat(started.get("interactions").get(0).get("side").asString()).isEqualTo("posting");
        assertThat(started.get("interactions").get(1).get("side").asString()).isEqualTo("agent");

        JsonNode byClient = body(mvc.perform(get("/api/admin/sessions/web-1")).andExpect(status().isOk()));
        JsonNode byServer = body(mvc.perform(get("/api/admin/sessions/REQ-1")).andExpect(status().isOk()));
        assertThat(byClient).hasSize(1);
        assertThat(byServer).hasSize(1);
        assertThat(texts(byClient)).isEqualTo(texts(byServer));

        JsonNode answered = body(mvc.perform(post("/api/admin/sessions/web-1/interactions")
                .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"EUR is required.\"}"))
                .andExpect(status().isOk()));
        JsonNode again = body(mvc.perform(post("/api/admin/sessions/REQ-1/interactions")
                .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"And AC-1 cites it.\"}"))
                .andExpect(status().isOk()));

        assertThat(texts(answered)).contains("EUR is required.", "READY\ncited");
        assertThat(again.get("status").asString()).isEqualTo("completed");
        assertThat(again.get("reason").isNull()).isTrue();
        assertThat(texts(again)).contains("And AC-1 cites it.");
    }

    @Test
    void aStartWithNoClientIdIsListedAndReadByItsServerSessionId() throws Exception {
        MockMvc mvc = mvc("");

        JsonNode started = body(mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"serverSessionId\":\"REQ-9\",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\"}"))
                .andExpect(status().isOk()));
        JsonNode listed = body(mvc.perform(get("/api/admin/sessions")).andExpect(status().isOk()));

        assertThat(started.get("clientId").isNull()).isTrue();
        assertThat(started.get("serverSessionId").asString()).isEqualTo("REQ-9");
        assertThat(started.get("riskTier").asString()).isEqualTo("low");
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).get("serverSessionId").asString()).isEqualTo("REQ-9");
        assertThat(listed.get(0).get("clientId").isNull()).isTrue();
        assertThat(listed.get(0).get("status").asString()).isEqualTo("waiting");
        mvc.perform(get("/api/admin/sessions/REQ-9")).andExpect(status().isOk());
    }

    @Test
    void aStartThatOmitsTheServerSessionIdMintsOne() throws Exception {
        MockMvc mvc = mvc("");

        JsonNode started = body(mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"web-9\",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\",\"riskTier\":\" \"}"))
                .andExpect(status().isOk()));

        String serverSessionId = started.get("serverSessionId").asString();
        assertThat(serverSessionId).isNotBlank().isNotEqualTo("web-9");
        mvc.perform(get("/api/admin/sessions/" + serverSessionId)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/sessions/web-9")).andExpect(status().isOk());

        JsonNode blank = body(mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\" \",\"serverSessionId\":\" \",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\"}"))
                .andExpect(status().isOk()));
        assertThat(blank.get("clientId").isNull()).isTrue();
        assertThat(blank.get("serverSessionId").asString()).isNotBlank();
    }

    @Test
    void anUnknownIdAndACrossBindingAndABadStartAreRefused() throws Exception {
        MockMvc mvc = mvc("");
        mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"web-1\",\"serverSessionId\":\"REQ-1\",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/admin/sessions/missing")).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/sessions/missing/interactions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"EUR.\"}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"web-2\",\"serverSessionId\":\"REQ-1\",\"text\":\"Other.\",\"owner\":\"Ada Lovelace\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"serverSessionId\":\"REQ-3\",\"text\":\"Charge.\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"serverSessionId\":\"REQ-4\",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\",\"riskTier\":\"extreme\"}"))
                .andExpect(status().isBadRequest());

        assertThat(this.memory.history(new WorkId("REQ-3"))).isEmpty();
        assertThat(this.memory.history(new WorkId("REQ-4"))).isEmpty();
        assertThat(new SessionIndex(this.memory).find("web-1").orElseThrow().serverSessionId()).isEqualTo("REQ-1");
    }

    @Test
    void aReusedClientIdReturnsEverySessionAndAPostNeedsTheServerSessionId() throws Exception {
        MockMvc mvc = mvc("");
        mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"web-1\",\"serverSessionId\":\"REQ-1\",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"web-1\",\"serverSessionId\":\"REQ-2\",\"text\":\"Keep the ledger.\",\"owner\":\"Ada Lovelace\"}"))
                .andExpect(status().isOk());

        JsonNode matches = body(mvc.perform(get("/api/admin/sessions/web-1")).andExpect(status().isOk()));
        JsonNode one = body(mvc.perform(get("/api/admin/sessions/REQ-2")).andExpect(status().isOk()));

        assertThat(matches).hasSize(2);
        assertThat(matches.get(0).get("serverSessionId").asString()).isEqualTo("REQ-1");
        assertThat(matches.get(1).get("serverSessionId").asString()).isEqualTo("REQ-2");
        assertThat(matches.get(0).get("clientId").asString()).isEqualTo("web-1");
        assertThat(texts(matches.get(1))).containsExactly("Keep the ledger.", "NEEDS_CLARIFICATION\nunclear");
        assertThat(one).hasSize(1);
        assertThat(one.get(0).get("serverSessionId").asString()).isEqualTo("REQ-2");
        mvc.perform(post("/api/admin/sessions/web-1/interactions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"EUR.\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/sessions/REQ-2/interactions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"EUR.\"}")).andExpect(status().isOk());
        assertThat(new SessionIndex(this.memory).find("web-1")).isEmpty();
        assertThat(new SessionIndex(this.memory).matching("web-1")).hasSize(2);
    }

    @Test
    void aVerdictWithoutAStatusOrARationaleIsStillAnAgentTurn() throws Exception {
        MockMvc mvc = mvc("");
        mvc.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"serverSessionId\":\"REQ-8\",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\"}"))
                .andExpect(status().isOk());
        WorkId work = new WorkId("REQ-8");
        this.memory.append(work, this.memory.head(work), Producer.agent("readiness"), List.of(
                new NewEntry(MemoryId.DECISIONS, "note", "not a verdict"),
                this.codec.entry(MemoryId.DECISIONS, new ReadinessVerdict(null, 0, null, null, null))));
        new RunBoard(this.memory, this.codec, work).record(new RunGovernance("  ", RiskTier.HIGH));

        JsonNode session = body(mvc.perform(get("/api/admin/sessions/REQ-8")).andExpect(status().isOk())).get(0);

        assertThat(texts(session)).contains("");
        assertThat(session.get("interactions").get(2).get("questions")).isEmpty();
        assertThat(texts(session)).doesNotContain("not a verdict");
        assertThat(session.get("owner").isNull()).isTrue();
        assertThat(session.get("riskTier").asString()).isEqualTo("high");
    }

    @Test
    void aRecordedWorkWithNoRunIsListedWithoutAStatus() throws Exception {
        new SessionIndex(this.memory).record(new WorkId("orphan"));
        MockMvc mvc = mvc("");

        JsonNode listed = body(mvc.perform(get("/api/admin/sessions")).andExpect(status().isOk()));
        JsonNode session = body(mvc.perform(get("/api/admin/sessions/orphan")).andExpect(status().isOk())).get(0);

        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).get("status").isNull()).isTrue();
        assertThat(session.get("status").isNull()).isTrue();
        assertThat(session.get("owner").isNull()).isTrue();
        assertThat(session.get("interactions")).isEmpty();
    }

    @Test
    void aTokenIsRequiredWhenOneIsSet() throws Exception {
        MockMvc gated = mvc("secret");
        String body = "{\"serverSessionId\":\"REQ-3\",\"text\":\"Charge.\",\"owner\":\"Ada Lovelace\"}";

        gated.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        gated.perform(post("/api/admin/sessions").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("Authorization", "Bearer secret")).andExpect(status().isOk());
    }

    private MockMvc mvc(String token) {
        MockEnvironment environment = new MockEnvironment();
        if (!token.isEmpty()) {
            environment.setProperty("factory.admin.token", token);
        }
        return MockMvcBuilders.standaloneSetup(new SessionController(this.intake, this.memory, this.codec))
                .setControllerAdvice(new AdminConfig.MissingPass())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
                .addFilters(new AdminTokenFilter(environment))
                .build();
    }

    private JsonNode body(org.springframework.test.web.servlet.ResultActions actions) throws Exception {
        MvcResult result = actions.andReturn();
        return this.json.readTree(result.getResponse().getContentAsString());
    }

    private static List<String> texts(JsonNode session) {
        JsonNode view = session.isArray() ? session.get(0) : session;
        return view.get("interactions").valueStream().map(interaction -> interaction.get("text").asString()).toList();
    }

    /** Writes the readiness verdict the pack would, then the run's status and its owner. */
    private RunDriver driver() {
        return request -> {
            this.requests.add(request);
            WorkId work = request.work();
            boolean answered = !this.memory.visible(work, MemoryId.PRIOR_QA).isEmpty();
            ReadinessVerdict verdict = answered
                    ? new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "cited")
                    : new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4, List.of("currency"), List.of(),
                            "unclear");
            this.memory.append(work, this.memory.head(work), Producer.agent("readiness"),
                    List.of(this.codec.entry(MemoryId.DECISIONS, verdict)));
            RunBoard board = new RunBoard(this.memory, this.codec, work);
            if (board.governance().isEmpty() && !request.owner().isBlank()) {
                RiskTier tier = request.riskTier() == null ? RiskTier.LOW : request.riskTier();
                board.record(new RunGovernance(request.owner(), tier));
            }
            RunStatus status = answered ? RunStatus.COMPLETED : RunStatus.WAITING;
            String reason = answered ? null : RunState.AWAITING_ANSWERS;
            RunState state = new RunState(status, reason, null,
                    request.contexts().stream().map(ContextId::value).toList(), 1, 1, 0, 1);
            board.record(state);
            return new RunResult(state, 1);
        };
    }
}
