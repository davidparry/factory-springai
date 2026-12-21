package com.davidparry.factory.a2a;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;

import org.a2aproject.sdk.common.A2AHeaders;
import org.a2aproject.sdk.spec.AgentInterface;
import org.a2aproject.sdk.spec.InternalError;
import org.a2aproject.sdk.spec.InvalidParamsError;
import org.a2aproject.sdk.spec.InvalidRequestError;
import org.a2aproject.sdk.spec.JSONParseError;
import org.a2aproject.sdk.spec.MethodNotFoundError;
import org.a2aproject.sdk.spec.TaskNotCancelableError;
import org.a2aproject.sdk.spec.TaskNotFoundError;
import org.a2aproject.sdk.spec.UnsupportedOperationError;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.checkpoint.InMemoryCheckpointStore;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.graph.GraphRunDriver;
import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.admin.RunTokenFilter;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The A2A server over HTTP, on the graph engine with agents that answer at once: readiness asks about
 * the currency until the work has an answer, then design and traceability complete the run.
 */
class A2aServerTest {

    private static final String REQUIREMENTS = "Charge the card in the customer's currency. AC-1: the card is charged.";

    private static final String OWNER = "{\"owner\":\"Ada Lovelace\"}";

    private final MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    private final JsonMapper json = JsonMapper.builder().build();

    private final KillSwitch killSwitch = new KillSwitch(false);

    private final InMemoryCheckpointStore checkpoints = new InMemoryCheckpointStore();

    private final Map<AgentId, HumanRules> rules = new HashMap<>();

    private final List<A2aServer> servers = new ArrayList<>();

    private List<List<String>> asks = List.of(List.of("currency"));

    private boolean ready;

    private boolean designFails;

    private Duration wait = Duration.ofMinutes(1);

    private CountDownLatch readiness = new CountDownLatch(0);

    @AfterEach
    void closeServers() {
        this.servers.forEach(A2aServer::close);
    }

    @Test
    void aRunWaitingForAnswersAsksForThemAndTheReplyCompletesItWithItsDesign() throws Exception {
        MockMvc mvc = mvc("", "");

        JsonNode asked = task(call(mvc, "SendMessage", send("REQ-1", null, text(REQUIREMENTS), data(
                "{\"owner\":\"Ada Lovelace\",\"riskTier\":\"medium\",\"contexts\":[\"billing\"],\"publishTo\":[\"billing\"]}"))));
        assertThat(asked.get("contextId").asString()).isEqualTo("REQ-1");
        assertThat(state(asked)).isEqualTo("TASK_STATE_INPUT_REQUIRED");
        JsonNode question = asked.get("status").get("message").get("parts");
        assertThat(question.get(0).get("text").asString())
            .isEqualTo("The requirements need answers before design: currency");
        JsonNode waiting = question.get(1).get("data");
        assertThat(waiting.get("work").asString()).isEqualTo("REQ-1");
        assertThat(waiting.get("status").asString()).isEqualTo("waiting");
        assertThat(waiting.get("reason").asString()).isEqualTo("awaiting-answers");
        assertThat(waiting.get("questions").get(0).asString()).isEqualTo("currency");
        assertThat(waiting.has("request")).isFalse();

        String task = asked.get("id").asString();
        JsonNode done = task(call(mvc, "SendMessage", send("REQ-1", task, text("EUR is required."))));
        assertThat(state(done)).isEqualTo("TASK_STATE_COMPLETED");
        assertThat(ids(done.get("artifacts"))).as("with no checkout, the setup finds nothing to test")
            .containsExactly("design.components", "design.risks", "design.task-plan", "traceability",
                    "architecture.design-review", "design.technical", "tests.setup");
        assertThat(done.get("artifacts").get(1).get("parts").get(0).get("data").get("risks").get(0).asString())
            .isEqualTo("scope");
        assertThat(this.checkpoints.getLatestSnapshot(new RunIdentification("REQ-1", task))).isNull();

        RunBoard board = board("REQ-1");
        assertThat(board.state().orElseThrow().status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(board.state().orElseThrow().contexts()).containsExactly("billing");
        assertThat(board.state().orElseThrow().publishTo()).containsExactly("billing");
        assertThat(board.governance().orElseThrow().owner()).isEqualTo("Ada Lovelace");
        assertThat(board.governance().orElseThrow().tier()).isEqualTo(RiskTier.MEDIUM);
        assertThat(answers("REQ-1")).containsExactly("EUR is required.");

        JsonNode got = call(mvc, "GetTask", "{\"id\":\"" + task + "\"}").get("result");
        assertThat(state(got)).isEqualTo("TASK_STATE_COMPLETED");
        assertThat(ids(got.get("artifacts"))).hasSize(7);
    }

    @Test
    void aRunWaitingWithoutQuestionsStillAsksForAnswers() throws Exception {
        this.asks = List.of(List.of());
        MockMvc mvc = mvc("", "");

        JsonNode asked = task(call(mvc, "SendMessage", send("REQ-2", null, text(REQUIREMENTS), data(OWNER))));

        JsonNode parts = asked.get("status").get("message").get("parts");
        assertThat(parts.get(0).get("text").asString()).isEqualTo("The requirements need answers before design.");
        assertThat(parts.get(1).get("data").get("questions").isEmpty()).isTrue();
    }

    @Test
    void aRunWaitingForAPersonSaysOnlyWhatItWaitsOnAndAReplyIsNotAnAnswer() throws Exception {
        this.ready = true;
        this.rules.put(AgentId.DESIGN_COMPONENTS, review());
        MockMvc mvc = mvc("", "");

        JsonNode asked = task(call(mvc, "SendMessage", send("REQ-3", null, text(REQUIREMENTS), data(OWNER))));
        assertThat(state(asked)).isEqualTo("TASK_STATE_INPUT_REQUIRED");
        JsonNode parts = asked.get("status").get("message").get("parts");
        assertThat(parts.get(0).get("text").asString())
            .isEqualTo("Waiting for a person to review design.components#1, on the request's page.");
        JsonNode waiting = parts.get(1).get("data");
        assertThat(waiting.get("reason").asString()).isEqualTo("awaiting-approval");
        assertThat(waiting.get("request").get("kind").asString()).isEqualTo("review");
        assertThat(waiting.get("request").get("step").asString()).isEqualTo("design.components#1");
        assertThat(waiting.get("request").get("expiresAt").asString()).endsWith("Z");
        assertThat(waiting.has("questions")).isFalse();
        assertThat(asked.toString()).doesNotContain("hitl.example.test");

        JsonNode again = task(call(mvc, "SendMessage", send("REQ-3", asked.get("id").asString(), text("Looks fine."))));
        assertThat(state(again)).isEqualTo("TASK_STATE_INPUT_REQUIRED");
        assertThat(answers("REQ-3")).isEmpty();
    }

    @Test
    void aRunThatEndsOtherwiseFailsItsTaskAndLeavesNoCheckpoint() throws Exception {
        this.killSwitch.engage();
        MockMvc mvc = mvc("", "");

        JsonNode failed = task(call(mvc, "SendMessage", send("REQ-4", null, text(REQUIREMENTS), data(OWNER))));

        assertThat(state(failed)).isEqualTo("TASK_STATE_FAILED");
        assertThat(this.checkpoints.getLatestSnapshot(new RunIdentification("REQ-4", failed.get("id").asString())))
            .isNull();
        RunState state = board("REQ-4").state().orElseThrow();
        assertThat(state.status()).isEqualTo(RunStatus.TERMINATED);
        assertThat(state.reason()).isEqualTo("kill-switch");
    }

    @Test
    void aStartTheIntakeRefusesFailsItsTaskAndWritesNothing() throws Exception {
        MockMvc mvc = mvc("", "");

        JsonNode unowned = task(call(mvc, "SendMessage", send("REQ-5", null, text(REQUIREMENTS))));
        JsonNode untiered = task(call(mvc, "SendMessage", send("REQ-6", null, text(REQUIREMENTS),
                data("{\"owner\":\"Ada Lovelace\",\"riskTier\":\"extreme\"}"))));

        assertThat(state(unowned)).isEqualTo("TASK_STATE_FAILED");
        assertThat(state(untiered)).isEqualTo("TASK_STATE_FAILED");
        assertThat(this.memory.history(new WorkId("REQ-5"))).isEmpty();
        assertThat(this.memory.history(new WorkId("REQ-6"))).isEmpty();
    }

    @Test
    void aWaitingTaskCanBeCancelledAndItsRunStaysOnTheBoard() throws Exception {
        MockMvc mvc = mvc("", "");
        String task = task(call(mvc, "SendMessage", send("REQ-7", null, text(REQUIREMENTS), data(OWNER))))
            .get("id").asString();
        assertThat(this.checkpoints.getLatestSnapshot(new RunIdentification("REQ-7", task))).isNotNull();

        JsonNode cancelled = call(mvc, "CancelTask", "{\"id\":\"" + task + "\"}").get("result");

        assertThat(state(cancelled)).isEqualTo("TASK_STATE_CANCELED");
        assertThat(this.checkpoints.getLatestSnapshot(new RunIdentification("REQ-7", task))).isNull();
        assertThat(board("REQ-7").state().orElseThrow().status()).isEqualTo(RunStatus.WAITING);
        assertThat(code(call(mvc, "CancelTask", "{\"id\":\"" + task + "\"}")))
            .isEqualTo(new TaskNotCancelableError().getCode());
    }

    @Test
    void aNewTaskCarriesOnWithWorkAnEarlierTaskBegan() throws Exception {
        MockMvc mvc = mvc("", "");
        task(call(mvc, "SendMessage", send("REQ-8", null, text(REQUIREMENTS), data(OWNER))));

        JsonNode done = task(call(mvc, "SendMessage", send("REQ-8", null, text("EUR is required."))));

        assertThat(state(done)).isEqualTo("TASK_STATE_COMPLETED");
        assertThat(answers("REQ-8")).containsExactly("EUR is required.");
    }

    @Test
    void aRunStillUnclearAfterAnAnswerAsksTheNewestRoundsQuestions() throws Exception {
        this.asks = List.of(List.of("currency"), List.of("tax"));
        MockMvc mvc = mvc("", "");
        String task = task(call(mvc, "SendMessage", send("REQ-11", null, text(REQUIREMENTS), data(OWNER))))
            .get("id").asString();

        JsonNode again = task(call(mvc, "SendMessage", send("REQ-11", task, text("EUR is required."))));

        assertThat(state(again)).isEqualTo("TASK_STATE_INPUT_REQUIRED");
        assertThat(again.get("status").get("message").get("parts").get(0).get("text").asString())
            .isEqualTo("The requirements need answers before design: tax");
        JsonNode done = task(call(mvc, "SendMessage", send("REQ-11", task, text("Prices include VAT."))));
        assertThat(state(done)).isEqualTo("TASK_STATE_COMPLETED");
        assertThat(answers("REQ-11")).containsExactly("EUR is required.", "Prices include VAT.");
    }

    @Test
    void onlyADataPartHoldingAnObjectNamesTheStartsOptions() throws Exception {
        MockMvc mvc = mvc("", "");

        JsonNode asked = task(call(mvc, "SendMessage", send("REQ-12", null, text(REQUIREMENTS),
                data("[\"billing\"]"), data(OWNER))));

        assertThat(state(asked)).isEqualTo("TASK_STATE_INPUT_REQUIRED");
        assertThat(board("REQ-12").governance().orElseThrow().owner()).isEqualTo("Ada Lovelace");
        assertThat(board("REQ-12").state().orElseThrow().contexts()).isEmpty();
    }

    @Test
    void aRunWaitingForAPersonToDecideOnAFailureSaysSo() throws Exception {
        this.ready = true;
        this.designFails = true;
        this.rules.put(AgentId.DESIGN_COMPONENTS, failed());
        MockMvc mvc = mvc("", "");

        JsonNode asked = task(call(mvc, "SendMessage", send("REQ-13", null, text(REQUIREMENTS), data(OWNER))));

        assertThat(state(asked)).isEqualTo("TASK_STATE_INPUT_REQUIRED");
        JsonNode parts = asked.get("status").get("message").get("parts");
        assertThat(parts.get(0).get("text").asString())
            .isEqualTo("Waiting for a person to decide on the failure of design.components#1, on the request's page.");
        assertThat(parts.get(1).get("data").get("reason").asString()).isEqualTo("awaiting-decision");
        assertThat(parts.get(1).get("data").get("request").get("kind").asString()).isEqualTo("failure");
    }

    @Test
    void aReplyDrivesOnARunWhosePersonDecidedWithNoPassSinceAndFinishedWorkAnswersWithItsDesign() throws Exception {
        this.ready = true;
        this.rules.put(AgentId.DESIGN_COMPONENTS, review());
        MockMvc mvc = mvc("", "");
        String task = task(call(mvc, "SendMessage", send("REQ-14", null, text(REQUIREMENTS), data(OWNER))))
            .get("id").asString();
        approve("REQ-14");

        JsonNode done = task(call(mvc, "SendMessage", send("REQ-14", task, text("Approved on the page."))));

        assertThat(state(done)).isEqualTo("TASK_STATE_COMPLETED");
        assertThat(ids(done.get("artifacts"))).hasSize(7);
        List<String> answered = answers("REQ-14");
        JsonNode later = task(call(mvc, "SendMessage", send("REQ-14", null, text("Is there anything new?"))));
        assertThat(state(later)).isEqualTo("TASK_STATE_COMPLETED");
        assertThat(ids(later.get("artifacts"))).hasSize(7);
        assertThat(answers("REQ-14")).as("a message to finished work is no answer").isEqualTo(answered);
    }

    @Test
    void aPassLongerThanTheWaitLeavesTheTaskWorkingUntilItStops() throws Exception {
        this.wait = Duration.ZERO;
        this.readiness = new CountDownLatch(1);
        MockMvc mvc = mvc("", "");

        JsonNode working = task(call(mvc, "SendMessage", send("REQ-10", null, text(REQUIREMENTS), data(OWNER))));
        String task = working.get("id").asString();
        assertThat(state(working)).isIn("TASK_STATE_SUBMITTED", "TASK_STATE_WORKING");
        JsonNode reply = call(mvc, "SendMessage", send("REQ-10", task, text("EUR is required.")));
        assertThat(code(reply)).isEqualTo(new UnsupportedOperationError().getCode());
        assertThat(code(call(mvc, "CancelTask", "{\"id\":\"" + task + "\"}")))
            .isEqualTo(new TaskNotCancelableError().getCode());

        this.readiness.countDown();
        JsonNode asked = await(mvc, task, "TASK_STATE_INPUT_REQUIRED");
        assertThat(asked.get("status").get("message").get("parts").get(0).get("text").asString())
            .isEqualTo("The requirements need answers before design: currency");
        assertThat(answers("REQ-10")).isEmpty();

        call(mvc, "SendMessage", send("REQ-10", task, text("EUR is required.")));
        JsonNode done = await(mvc, task, "TASK_STATE_COMPLETED");
        assertThat(ids(done.get("artifacts"))).hasSize(7);
        assertThat(answers("REQ-10")).containsExactly("EUR is required.");
    }

    @Test
    void methodsTheServerDoesNotServeAnswerUnsupported() throws Exception {
        MockMvc mvc = mvc("", "");
        int unsupported = new UnsupportedOperationError().getCode();

        assertThat(code(call(mvc, "ListTasks", "{}"))).isEqualTo(unsupported);
        assertThat(code(call(mvc, "SendStreamingMessage", send("REQ-9", null, text(REQUIREMENTS)))))
            .isEqualTo(unsupported);
        assertThat(code(call(mvc, "SubscribeToTask", "{\"id\":\"task\"}"))).isEqualTo(unsupported);
        JsonNode missing = call(mvc, "GetTask", "{\"id\":\"missing\"}");
        assertThat(code(missing)).isEqualTo(new TaskNotFoundError().getCode());
        assertThat(missing.get("id").asInt()).isEqualTo(1);
        assertThat(this.memory.history(new WorkId("REQ-9"))).isEmpty();
    }

    @Test
    void malformedRequestsAnswerJsonRpcErrors() throws Exception {
        MockMvc mvc = mvc("", "");

        assertThat(code(raw(mvc, "{\"jsonrpc\":"))).isEqualTo(new JSONParseError().getCode());
        assertThat(code(raw(mvc, "[1]"))).isEqualTo(new InvalidRequestError().getCode());
        JsonNode methodless = raw(mvc, "{\"jsonrpc\":\"2.0\",\"id\":7}");
        assertThat(code(methodless)).isEqualTo(new InvalidRequestError().getCode());
        assertThat(methodless.get("id").asInt()).isEqualTo(7);
        assertThat(code(raw(mvc, "{\"jsonrpc\":\"2.0\",\"id\":8,\"method\":\"Nope\"}")))
            .isEqualTo(new MethodNotFoundError().getCode());
        assertThat(code(raw(mvc, "{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"GetTask\",\"params\":{\"nope\":1}}")))
            .isEqualTo(new InvalidParamsError().getCode());
        assertThat(code(raw(mvc, "{\"jsonrpc\":\"2.0\",\"id\":10,\"method\":{}}")))
            .isEqualTo(new InternalError("Internal error").getCode());
    }

    @Test
    void theRunTokenGuardsTheServerAndNotItsCard() throws Exception {
        MockMvc mvc = mvc("secret", "");
        String body = request("GetTask", "{\"id\":\"missing\"}");

        mvc.perform(post("/a2a").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized());
        JsonNode answered = read(mvc.perform(post("/a2a").contentType(MediaType.APPLICATION_JSON).content(body)
            .header(A2AHeaders.A2A_VERSION, AgentInterface.CURRENT_PROTOCOL_VERSION)
            .header("Authorization", "Bearer secret")).andExpect(status().isOk()));
        assertThat(code(answered)).isEqualTo(new TaskNotFoundError().getCode());

        JsonNode card = read(mvc.perform(get("/.well-known/agent-card.json")).andExpect(status().isOk()));
        assertThat(card.get("securitySchemes").has("runToken")).isTrue();
        assertThat(card.get("securityRequirements").isEmpty()).isFalse();
        assertThat(card.get("supportedInterfaces").get(0).get("url").asString()).isEqualTo("http://localhost/a2a");
    }

    @Test
    void theCardOffersTheDesignSkillOverJsonRpcAtTheConfiguredAddress() throws Exception {
        MockMvc mvc = mvc("", "https://factory.example.test/a2a");

        JsonNode card = read(mvc.perform(get("/.well-known/agent-card.json")).andExpect(status().isOk()));

        assertThat(card.get("name").asString()).isEqualTo("factory");
        assertThat(card.get("version").asString()).isEqualTo("test");
        assertThat(card.get("skills").get(0).get("id").asString()).isEqualTo("design");
        assertThat(card.get("capabilities").get("streaming").asBoolean()).isFalse();
        assertThat(card.get("capabilities").get("pushNotifications").asBoolean()).isFalse();
        JsonNode endpoint = card.get("supportedInterfaces").get(0);
        assertThat(endpoint.get("protocolBinding").asString()).isEqualTo("JSONRPC");
        assertThat(endpoint.get("url").asString()).isEqualTo("https://factory.example.test/a2a");
        assertThat(card.path("securitySchemes").has("runToken")).isFalse();
    }

    private MockMvc mvc(String token, String url) {
        MockEnvironment environment = new MockEnvironment();
        if (!token.isEmpty()) {
            environment.setProperty("factory.runs.token", token);
        }
        IntakePump intake = new IntakePump(new InMemoryRunIntake(), this.memory, driver());
        A2aServer server = new A2aServer(WorkAgent.of(intake, this.memory, this.codec, this.json, this.checkpoints),
                this.checkpoints, A2aServer.card("test", "/a2a", !token.isEmpty()), this.wait);
        this.servers.add(server);
        return MockMvcBuilders.standaloneSetup(new A2aController(server, url))
            .addFilters(new RunTokenFilter(environment))
            .build();
    }

    private JsonNode call(MockMvc mvc, String method, String params) throws Exception {
        return raw(mvc, request(method, params));
    }

    private JsonNode raw(MockMvc mvc, String body) throws Exception {
        return read(mvc.perform(post("/a2a").contentType(MediaType.APPLICATION_JSON).content(body)
            .header(A2AHeaders.A2A_VERSION, AgentInterface.CURRENT_PROTOCOL_VERSION)).andExpect(status().isOk()));
    }

    private JsonNode read(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }

    private static String request(String method, String params) {
        return "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"" + method + "\",\"params\":" + params + "}";
    }

    private static String send(String context, String task, String... parts) {
        return "{\"message\":{\"messageId\":\"" + java.util.UUID.randomUUID() + "\",\"contextId\":\"" + context + "\","
                + (task == null ? "" : "\"taskId\":\"" + task + "\",") + "\"role\":\"ROLE_USER\",\"parts\":["
                + String.join(",", parts) + "]}}";
    }

    private static String text(String text) {
        return "{\"text\":\"" + text.replace("\"", "\\\"") + "\"}";
    }

    private static String data(String json) {
        return "{\"data\":" + json + "}";
    }

    /** The task once getting it shows {@code state}, within ten seconds. */
    private JsonNode await(MockMvc mvc, String task, String state) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        JsonNode got = call(mvc, "GetTask", "{\"id\":\"" + task + "\"}").get("result");
        while (!state(got).equals(state) && System.nanoTime() < deadline) {
            Thread.sleep(20);
            got = call(mvc, "GetTask", "{\"id\":\"" + task + "\"}").get("result");
        }
        assertThat(state(got)).isEqualTo(state);
        return got;
    }

    private static JsonNode task(JsonNode response) {
        assertThat(response.has("error")).as("error %s", response.get("error")).isFalse();
        return response.get("result").get("task");
    }

    private static String state(JsonNode task) {
        return task.get("status").get("state").asString();
    }

    private static int code(JsonNode response) {
        return response.get("error").get("code").asInt();
    }

    private static List<String> ids(JsonNode artifacts) {
        List<String> ids = new ArrayList<>();
        for (JsonNode artifact : artifacts) {
            ids.add(artifact.get("artifactId").asString());
        }
        return ids;
    }

    private RunBoard board(String work) {
        return new RunBoard(this.memory, this.codec, new WorkId(work));
    }

    private List<String> answers(String work) {
        List<String> answers = new ArrayList<>();
        for (MemoryEntry entry : this.memory.visible(new WorkId(work), MemoryId.PRIOR_QA)) {
            answers.add(this.codec.decode(entry, String.class));
        }
        return answers;
    }

    private static HumanRules review() {
        return rules(new AskCondition.Always());
    }

    private static HumanRules failed() {
        return rules(new AskCondition.Failed());
    }

    private static HumanRules rules(AskCondition when) {
        HumanPage page = new HumanPage("{{step}}", values -> "<p>" + values.step() + "</p>", when.kind().outcomes(),
                "{\"type\":\"object\"}", "{}");
        return new HumanRules(List.of(new AskRule(1, when, page, List.of())), List.of("team"), null,
                HumanRules.DEFAULT_MAX_RERUNS);
    }

    /** Records a person's approval of the work's newest request, as the request's page does, with no pass after it. */
    private void approve(String work) {
        WorkId id = new WorkId(work);
        HumanRequest request = board(work).humanRequests().getLast();
        HumanDecision decision = new HumanDecision(request.id(), request.step(), HumanOutcome.APPROVE.code(), "", "{}",
                System.currentTimeMillis(), "approve-" + work, "approve", "inbox:team");
        this.memory.append(id, this.memory.head(id), Producer.human(),
                List.of(this.codec.entry(MemoryId.HUMAN_DECISIONS, decision)));
    }

    private RunDriver driver() {
        StepRunner runner = new StepRunner(
                error -> error instanceof StepFailureException step ? step.failure()
                        : new StepFailure.Fatal("unexpected", error.getClass().getSimpleName()),
                RetryPolicy.defaults(), Clock.systemUTC(), pause -> {
                });
        Map<AgentId, Function<AgentSession, Object>> answers = Map.of(
                AgentId.READINESS, session -> {
                    try {
                        this.readiness.await();
                    }
                    catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                    int answered = this.memory.visible(session.workId(), MemoryId.PRIOR_QA).size();
                    return this.ready || answered >= this.asks.size()
                            ? new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "cited")
                            : new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4, this.asks.get(answered),
                                    List.of(), "unclear");
                },
                AgentId.DESIGN_COMPONENTS, session -> {
                    if (this.designFails) {
                        throw new IllegalStateException("the design failed");
                    }
                    return ComponentDraft.named("one", "Billing");
                },
                AgentId.REQUIREMENTS_CATALOG, session -> new com.davidparry.factory.domain.readiness.CatalogDraft(
                        List.of(new com.davidparry.factory.domain.readiness.CatalogDraft.Criterion("AC-1", "X happens"))),
                AgentId.DESIGN_RISKS, session -> new RiskList(List.of("scope")),
                AgentId.DESIGN_TASK_PLAN, session -> new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "charge"))),
                AgentId.TRACEABILITY, session -> new TraceabilityReport(List.of("AC-1")),
                AgentId.DESIGN_TECHNICAL, session -> new TechnicalDesign(List.of(new TechnicalDesign.Requirement(
                        "Charge", "As a service, I want the charge recorded, so that the ledger matches.",
                        "a charge is accepted", "it is stored", "the charge is recorded")),
                        "Record the charge with the build already there."));
        AgentCatalog catalog = new AgentCatalog() {
            @Override
            public <I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType) {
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
                        return outputType.cast(answers.get(id).apply(session));
                    }
                };
            }

            @Override
            public Set<AgentId> registered() {
                return answers.keySet();
            }
        };
        HumanGate gate = new HumanGate(HumanRulebook.of(this.rules), new SecureRequestTokens(),
                new HumanLinks(this.memory, this.codec), HumanNotifier.none(), Clock.systemUTC(),
                "https://hitl.example.test/r");
        return new GraphRunDriver(catalog, this.memory, this.codec, runner, RunLimits.defaults(), Clock.systemUTC(),
                RunObserver.none(), RunMemory.none(), work -> {
                }, new PromptScreen(), RunNotice.none(), RunArchive.none(), this.killSwitch, gate);
    }
}
