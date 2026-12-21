package com.davidparry.factory.a2a;

import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.a2aproject.sdk.A2A;
import org.a2aproject.sdk.client.Client;
import org.a2aproject.sdk.client.TaskEvent;
import org.a2aproject.sdk.client.config.ClientConfig;
import org.a2aproject.sdk.client.transport.jsonrpc.JSONRPCTransport;
import org.a2aproject.sdk.client.transport.jsonrpc.JSONRPCTransportConfigBuilder;
import org.a2aproject.sdk.client.transport.spi.interceptors.ClientCallContext;
import org.a2aproject.sdk.client.transport.spi.interceptors.auth.AuthInterceptor;
import org.a2aproject.sdk.client.transport.spi.interceptors.auth.InMemoryContextCredentialService;
import org.a2aproject.sdk.spec.A2AClientException;
import org.a2aproject.sdk.spec.AgentCard;
import org.a2aproject.sdk.spec.Artifact;
import org.a2aproject.sdk.spec.DataPart;
import org.a2aproject.sdk.spec.Message;
import org.a2aproject.sdk.spec.Part;
import org.a2aproject.sdk.spec.Task;
import org.a2aproject.sdk.spec.TaskQueryParams;
import org.a2aproject.sdk.spec.TaskState;
import org.a2aproject.sdk.spec.TextPart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.FactoryApplication;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.factory.testsupport.ScriptedScreenModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Another agent's view of the factory, over HTTP with the A2A SDK's own client: it reads the public
 * card, signs its calls with the run token the card asks for, answers the readiness question the
 * task comes back with, and gets the design as the task's artifacts. The run is the one
 * {@code /api/runs} reports. The models are scripted, so nothing leaves this machine.
 */
@SpringBootTest(classes = FactoryApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { "factory.a2a.enabled=true", "factory.runs.token=" + A2aServerIT.TOKEN })
@ActiveProfiles("local")
@Import({ ScriptedModels.class, A2aServerIT.ScriptedScreen.class,
        com.davidparry.factory.testsupport.NoCheckout.class })
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class A2aServerIT {

    static final String TOKEN = "a2a-it-token";

    private static final String NEEDS_CLARIFICATION = "{\"status\":\"NEEDS_CLARIFICATION\",\"confidence\":0.8,"
            + "\"missing\":[\"currency\"],\"criteriaChecklist\":[],\"rationale\":\"the currency is not named\"}";

    private static final String READY = "{\"status\":\"READY\",\"confidence\":0.92,\"missing\":[],"
            + "\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"AC-1 is cited\"}";

    private static final String COMPONENTS = "{\"components\":[{\"id\":\"billing\",\"name\":\"Billing\","
            + "\"responsibility\":\"Billing\",\"requirementIds\":[\"AC-1\"]}],\"rationale\":\"named in the requirements\"}";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void clearModelScripts() {
        this.judge.reset();
        this.design.reset();
    }

    @Test
    void anotherAgentAnswersTheReadinessQuestionAndGetsTheDesign() throws Exception {
        AgentCard card = A2A.getAgentCard(base(), null, Map.of());
        assertThat(card.securitySchemes()).containsKey("runToken");
        assertThat(card.supportedInterfaces()).singleElement()
            .satisfies(endpoint -> assertThat(endpoint.url()).isEqualTo(base() + "/a2a"));

        InMemoryContextCredentialService credentials = new InMemoryContextCredentialService();
        credentials.setCredential("caller", "runToken", TOKEN);
        ClientCallContext signed = new ClientCallContext(Map.of("sessionId", "caller"), Map.of());
        List<Task> tasks = new CopyOnWriteArrayList<>();
        try (Client client = Client.builder(card)
            .withTransport(JSONRPCTransport.class,
                    new JSONRPCTransportConfigBuilder().addInterceptor(new AuthInterceptor(credentials)))
            .clientConfig(ClientConfig.builder().setStreaming(false).build())
            .addConsumer((event, from) -> {
                if (event instanceof TaskEvent update) {
                    tasks.add(update.getTask());
                }
            })
            .build()) {
            this.judge.respondsWith(NEEDS_CLARIFICATION);
            Path application = Files.createTempDirectory("ledger-widget");
            Files.writeString(application.resolve("pom.xml"), """
                    <project>
                      <artifactId>ledger-widget</artifactId>
                      <properties><java.version>25</java.version></properties>
                    </project>
                    """);
            client.sendMessage(message("A2A-IT-1", null, new TextPart(
                    "Invoices are charged monthly. AC-1: an invoice is charged each month.\n\nRepository: https://github.com/davidparry/petstore-factory"),
                    new DataPart(Map.of("owner", "Ada Lovelace", "contexts", List.of("billing"),
                            "application", application.toString()))), signed);

            Task waiting = tasks.getLast();
            assertThat(waiting.contextId()).isEqualTo("A2A-IT-1");
            assertThat(waiting.status().state()).isEqualTo(TaskState.TASK_STATE_INPUT_REQUIRED);
            assertThat(text(waiting.status().message()))
                .isEqualTo("The requirements need answers before design: currency");
            assertThat(run("A2A-IT-1").get("status").asString()).isEqualTo("waiting");

            this.judge.respondsWith(READY);
            this.judge.respondsWith("{\"criteria\":[{\"id\":\"AC-1\",\"text\":\"Given a month ends, when invoices run,"
                    + " then an invoice is charged\"}],\"overlaps\":[]}");
            this.design.respondsWith(COMPONENTS);
            this.design.respondsWith("{\"risks\":[\"AC-1 scope\"]}");
            this.design.respondsWith("{\"tasks\":[{\"id\":\"t1\",\"requirementId\":\"AC-1\",\"summary\":\"do the work\"}]}");
            this.judge.respondsWith("{\"coveredRequirementIds\":[\"AC-1\"]}");
            this.design.respondsWith("{\"application\":{\"name\":\"ledger-widget\",\"language\":\"java\","
                    + "\"build\":\"maven\",\"present\":\"a library\"},\"changes\":[{\"requirementId\":\"AC-1\","
                    + "\"work\":\"Record the charge with the build already there.\"}],\"openDecisions\":[],"
                    + "\"requirements\":[{\"title\":\"Record the charge\",\"story\":"
                    + "\"As a service, I want the charge recorded, so that the ledger matches.\","
                    + "\"given\":\"a charge is accepted\",\"when\":\"it is stored\",\"then\":\"the charge is recorded\"}],"
                    + "\"design\":\"Record the charge with the build already there.\"}");
            client.sendMessage(message("A2A-IT-1", waiting.id(), new TextPart("Charges are in EUR.")), signed);

            Task done = tasks.getLast();
            assertThat(done.status().state()).isEqualTo(TaskState.TASK_STATE_COMPLETED);
            assertThat(done.artifacts()).extracting(Artifact::artifactId)
                .as("with no checkout, the design review approves without its model and the setup finds nothing to test")
                .containsExactly("design.components", "design.risks", "design.task-plan", "traceability",
                        "architecture.design-review", "design.technical", "tests.setup");
            assertThat(done.artifacts().getFirst().parts()).singleElement()
                .isInstanceOfSatisfying(DataPart.class, part -> assertThat(part.data().toString()).contains("Billing"));
            assertThat(client.getTask(new TaskQueryParams(done.id()), signed).status().state())
                .isEqualTo(TaskState.TASK_STATE_COMPLETED);
        }
        JsonNode run = run("A2A-IT-1");
        assertThat(run.get("status").asString()).isEqualTo("completed");
        assertThat(run.get("owner").asString()).isEqualTo("Ada Lovelace");
    }

    @Test
    void aCallerWithoutTheRunTokenIsRefusedBeforeAnyRunStarts() throws Exception {
        AgentCard card = A2A.getAgentCard(base(), null, Map.of());
        try (Client client = Client.builder(card)
            .withTransport(JSONRPCTransport.class, new JSONRPCTransportConfigBuilder())
            .clientConfig(ClientConfig.builder().setStreaming(false).build())
            .build()) {
            assertThatThrownBy(() -> client.sendMessage(message("A2A-IT-2", null, new TextPart("Must do X.")), null))
                .isInstanceOf(A2AClientException.class)
                .hasMessageContaining("Authentication failed");
        }
        HttpResponse<String> unsigned = this.http.send(HttpRequest.newBuilder(URI.create(base() + "/a2a"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"GetTask\","
                    + "\"params\":{\"id\":\"any\"}}"))
            .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(unsigned.statusCode()).isEqualTo(401);
        assertThat(get("/api/runs/A2A-IT-2").statusCode()).isEqualTo(404);
    }

    private static Message message(String context, String task, Part<?>... parts) {
        return Message.builder().role(Message.Role.ROLE_USER).messageId(UUID.randomUUID().toString())
            .contextId(context).taskId(task).parts(parts).build();
    }

    private static String text(Message message) {
        return message.parts().stream().filter(TextPart.class::isInstance).map(part -> ((TextPart) part).text())
            .findFirst().orElseThrow();
    }

    private JsonNode run(String work) throws Exception {
        HttpResponse<String> response = get("/api/runs/" + work);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return JSON.readTree(response.body());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return this.http.send(HttpRequest.newBuilder(URI.create(base() + path))
            .header("Authorization", "Bearer " + TOKEN).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private String base() {
        return "http://localhost:" + this.port;
    }

    /** The screen's model, which every run's text passes before the agents see it. */
    @TestConfiguration(proxyBeanMethods = false)
    static class ScriptedScreen {

        @Bean
        ScriptedScreenModel scriptedScreenModel() {
            return new ScriptedScreenModel();
        }
    }
}
