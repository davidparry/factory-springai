package com.davidparry.factory.intake;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.admin.RunTokenFilter;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeInbox;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunDriver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Events and webhooks queued behind the run token, each delivery once, with no pass on the caller's thread. */
class IntakeControllerTest {

    private static final String TOKEN = "intake-secret";

    private static final String START = """
            {"specversion":"1.0","id":"evt-1","source":"/tickets","type":"com.davidparry.factory.run.start",
             "subject":"REQ-1","time":"2026-12-04T10:00:00Z","datacontenttype":"application/json",
             "data":{"text":"Charge the card. AC-1: the charge is in EUR.","contexts":["billing"],
                     "owner":"Ada Lovelace","riskTier":"medium","priority":"high"}}
            """;

    private static final String WEBHOOK = """
            {"version":"4","groupKey":"{}:{alertname=\\"ToolLimitHitRepeatedly\\"}","truncatedAlerts":0,
             "status":"firing","receiver":"factory","groupLabels":{},"commonLabels":{},"commonAnnotations":{},
             "externalURL":"http://alertmanager:9093","alerts":[
              {"status":"firing","labels":{"alertname":"ToolLimitHitRepeatedly","tool":"searchRequirements"},
               "annotations":{"summary":"A tool keeps hitting its cap"},"startsAt":"2026-12-04T10:00:00Z",
               "endsAt":"0001-01-01T00:00:00Z","generatorURL":"http://prometheus:9090/graph","fingerprint":"abc123"},
              {"status":"firing","labels":{"alertname":"RequirementsBacklogStuck"},"annotations":{},
               "startsAt":"2026-12-04T09:30:00Z","fingerprint":"def456"},
              {"status":"resolved","labels":{"alertname":"Old"},"startsAt":"2026-12-03T00:00:00Z","fingerprint":"0ld"}]}
            """;

    private static final RunDriver NO_PASS = request -> {
        throw new AssertionError("the intake queues work and runs no pass");
    };

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final JsonMemoryCodec CODEC = new JsonMemoryCodec(JSON);

    private static final MemoryId PENDING = new MemoryId("intake-pending");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryRunIntake queue = new InMemoryRunIntake();

    private final MockMvc mvc = mvc(this.memory, "Grace Hopper");

    @Test
    void anEventIsQueuedAndAnswered202WithoutAPassAndOnlyOnce() throws Exception {
        MockHttpServletResponse first = send(this.mvc, "/api/intake/events", "application/cloudevents+json", START);

        assertThat(first.getStatus()).isEqualTo(202);
        assertThat(receipt(first).path("queued").get(0).asString()).isEqualTo("REQ-1");
        assertThat(first.getContentAsString()).doesNotContain("Charge the card");
        assertThat(this.queue.poll(10)).isEmpty();
        assertThat(pending(this.memory)).containsExactly(new IntakeMessage(new WorkId("REQ-1"),
                IntakeMessage.Kind.START, "Charge the card. AC-1: the charge is in EUR.", List.of("billing"),
                "Ada Lovelace", RiskTier.MEDIUM));

        MockHttpServletResponse again = send(this.mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE, START);

        assertThat(again.getStatus()).isEqualTo(202);
        assertThat(receipt(again).path("queued").isEmpty()).isTrue();
        assertThat(receipt(again).path("duplicates").get(0).asString()).isEqualTo("REQ-1");
        assertThat(pending(this.memory)).hasSize(1);
    }

    @Test
    void aWebhookQueuesEachFiringAlertOnceAndNoResolvedOne() throws Exception {
        MockHttpServletResponse first = send(this.mvc, "/api/intake/alertmanager", MediaType.APPLICATION_JSON_VALUE,
                WEBHOOK);

        assertThat(first.getStatus()).isEqualTo(202);
        assertThat(pending(this.memory)).extracting(message -> message.work().value())
                .containsExactly("alert-abc123-20261204T100000Z", "alert-def456-20261204T093000Z");
        assertThat(pending(this.memory)).extracting(IntakeMessage::owner).containsOnly("Grace Hopper");

        MockHttpServletResponse again = send(this.mvc, "/api/intake/alertmanager", MediaType.APPLICATION_JSON_VALUE,
                WEBHOOK);

        assertThat(again.getStatus()).isEqualTo(202);
        assertThat(receipt(again).path("duplicates").valueStream().map(JsonNode::asString).toList())
                .containsExactly("alert-abc123-20261204T100000Z", "alert-def456-20261204T093000Z");
        assertThat(pending(this.memory)).hasSize(2);
    }

    @Test
    void aRequestThePumpWouldRefuseQueuesAndMarksNothing() throws Exception {
        MockMvc unowned = mvc(this.memory, "");

        MockHttpServletResponse alerts = send(unowned, "/api/intake/alertmanager", MediaType.APPLICATION_JSON_VALUE,
                WEBHOOK);
        MockHttpServletResponse reserved = send(this.mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE,
                START.replace("\"REQ-1\"", "\"intake-seen-abc\""));

        assertThat(alerts.getStatus()).isEqualTo(400);
        assertThat(alerts.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(receipt(alerts).path("detail").asString()).isEqualTo("A start needs an owner");
        assertThat(reserved.getStatus()).isEqualTo(400);
        assertThat(receipt(reserved).path("detail").asString())
                .isEqualTo("Work ids starting with intake-seen- are reserved");
        assertThat(this.memory.head(IntakeInbox.WORK)).isZero();
        assertThat(send(unowned, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE, START).getStatus())
                .as("an event that names its owner needs none from the deployment")
                .isEqualTo(202);
    }

    @Test
    void aRequestTheIntakeCannotReadIsRefused() throws Exception {
        MockHttpServletResponse event = send(this.mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE,
                START.replace("\"1.0\"", "\"0.3\""));
        MockHttpServletResponse webhook = send(this.mvc, "/api/intake/alertmanager", MediaType.APPLICATION_JSON_VALUE,
                WEBHOOK.replace("\"version\":\"4\"", "\"version\":\"3\""));

        assertThat(event.getStatus()).isEqualTo(400);
        assertThat(receipt(event).path("detail").asString()).isEqualTo("A CloudEvent has specversion 1.0");
        assertThat(webhook.getStatus()).isEqualTo(400);
        assertThat(send(this.mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE, "{not json").getStatus())
                .isEqualTo(400);
        assertThat(send(this.mvc, "/api/intake/events", MediaType.TEXT_PLAIN_VALUE, START).getStatus())
                .isEqualTo(415);
        assertThat(this.memory.head(IntakeInbox.WORK)).isZero();
    }

    @Test
    void aDeliveryTheBoardCouldNotStoreIsTakenWhenItComesAgain() throws Exception {
        MemoryStore boards = spy(this.memory);
        doThrow(new IllegalStateException("board down")).doCallRealMethod()
                .when(boards).append(eq(IntakeInbox.WORK), anyLong(), any(), anyList());
        MockMvc mvc = mvc(boards, "Grace Hopper");

        assertThatThrownBy(() -> send(mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE, START))
                .hasRootCauseMessage("board down");
        assertThat(boards.head(IntakeInbox.WORK)).isZero();
        MockHttpServletResponse retried = send(mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE, START);

        assertThat(retried.getStatus()).isEqualTo(202);
        assertThat(pending(boards)).extracting(message -> message.work().value()).containsExactly("REQ-1");
    }

    @Test
    void aDeliveryTooLargeToPersistIsRefusedWithoutTakingItsKey() throws Exception {
        String text = "é".repeat(MemoryStore.MAX_PAYLOAD_BYTES / 2);
        MockHttpServletResponse response = send(this.mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE,
                START.replace("Charge the card.", text));

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(receipt(response).path("detail").asString()).isEqualTo("The intake message is too large to store");
        assertThat(this.memory.head(IntakeInbox.WORK)).isZero();
    }

    @Test
    void theRunTokenGuardsTheIntake() throws Exception {
        MockHttpServletResponse missing = this.mvc.perform(post("/api/intake/alertmanager")
                .contentType(MediaType.APPLICATION_JSON).content(WEBHOOK)).andReturn().getResponse();
        MockHttpServletResponse wrong = this.mvc.perform(post("/api/intake/events")
                .contentType(MediaType.APPLICATION_JSON).content(START).header("Authorization", "Bearer guess"))
                .andReturn().getResponse();

        assertThat(missing.getStatus()).isEqualTo(401);
        assertThat(wrong.getStatus()).isEqualTo(401);
        assertThat(this.memory.head(IntakeInbox.WORK)).isZero();
        assertThat(send(this.mvc, "/api/intake/events", MediaType.APPLICATION_JSON_VALUE, START).getStatus())
                .as("a refused request left no marker behind")
                .isEqualTo(202);
    }

    private MockMvc mvc(MemoryStore boards, String deploymentOwner) {
        MockEnvironment environment = new MockEnvironment();
        environment.setProperty("factory.runs.token", TOKEN);
        IntakePump pump = new IntakePump(this.queue, boards, NO_PASS, deploymentOwner);
        IntakeInbox inbox = new IntakeInbox(boards, CODEC, pump, PassLocks.none());
        return MockMvcBuilders.standaloneSetup(new IntakeController(inbox))
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JSON))
                .addFilters(new RunTokenFilter(environment))
                .build();
    }

    private static List<IntakeMessage> pending(MemoryStore boards) {
        return boards.visible(IntakeInbox.WORK, PENDING).stream().map(entry -> CODEC.decode(entry, IntakeMessage.class))
            .toList();
    }

    private static MockHttpServletResponse send(MockMvc mvc, String path, String type, String body) throws Exception {
        return mvc.perform(post(path).contentType(type).content(body).header("Authorization", "Bearer " + TOKEN))
                .andReturn()
                .getResponse();
    }

    private static JsonNode receipt(MockHttpServletResponse response) throws Exception {
        return JSON.readTree(response.getContentAsString());
    }
}
