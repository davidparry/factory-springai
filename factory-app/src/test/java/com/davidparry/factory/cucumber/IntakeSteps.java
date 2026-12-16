package com.davidparry.factory.cucumber;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.web.server.LocalServerPort;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RunIntake;
import com.davidparry.factory.domain.run.SeenDeliveries;
import com.davidparry.factory.intake.AlertmanagerPayload;
import com.davidparry.factory.intake.Delivery;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Work that arrives as an application event or an Alertmanager webhook, posted to this application
 * on its port, through its run token's filter and its intake controller, onto its queue and board
 * store. Nothing drains the queue in the scenarios' application, so each scenario reads it itself.
 * The deployment is Grace Hopper's, so the intake takes an alert, which names no owner, as hers.
 */
public class IntakeSteps {

    static final String TOKEN = "intake-scenarios";

    private static final String REQUIREMENTS = "Refund a duplicate charge. AC-1: the refund is in the charge's currency.";

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @LocalServerPort
    private int port;

    @Autowired
    private RunIntake queue;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private JsonMapper json;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    private String path;

    private String body;

    private String token = TOKEN;

    private WorkId work;

    private long headBefore;

    private int modelCallsBefore;

    private HttpResponse<String> response;

    @Given("an authenticated application event for {string}")
    public void anAuthenticatedApplicationEvent(String work) {
        this.queue.poll(100);
        this.work = new WorkId(work);
        this.path = "/api/intake/events";
        this.body = """
                {"specversion":"1.0","id":"%s","source":"/tickets","type":"com.davidparry.factory.run.start",
                 "subject":"%s","data":{"text":"%s","owner":"Ada Lovelace"}}
                """.formatted("evt-" + Instant.now().toEpochMilli(), work, REQUIREMENTS);
    }

    @When("the event is received")
    public void theEventIsReceived() {
        this.headBefore = this.memory.head(this.work);
        this.modelCallsBefore = this.judge.callCount() + this.design.callCount();
        deliver();
    }

    @Then("the caller gets 2xx without waiting for the LLM")
    public void theCallerGets2xxWithoutWaitingForTheLlm() {
        theCallerGets2xx();
        assertThat(this.judge.callCount() + this.design.callCount()).as("no model was called")
                .isEqualTo(this.modelCallsBefore);
        assertThat(this.memory.head(this.work)).as("no pass wrote to the board").isEqualTo(this.headBefore);
    }

    @Then("the run is enqueued")
    public void theRunIsEnqueued() {
        assertThat(this.queue.poll(10)).singleElement().satisfies(message -> {
            assertThat(message.work()).isEqualTo(this.work);
            assertThat(message.kind()).isEqualTo(IntakeMessage.Kind.START);
            assertThat(message.text()).isEqualTo(REQUIREMENTS);
            assertThat(message.owner()).isEqualTo("Ada Lovelace");
        });
    }

    @Given("an Alertmanager v4 payload with fingerprint {string} has already been handled")
    public void anAlertHasAlreadyBeenHandled(String fingerprint) {
        aWebhookFiring(fingerprint);
        deliver();
        theCallerGets2xx();
        assertThat(this.queue.poll(10)).as("the first delivery was queued").singleElement()
                .satisfies(message -> assertThat(message.work().value()).startsWith("alert-" + fingerprint + "-"));
    }

    @When("the same payload is delivered again")
    public void theSamePayloadIsDeliveredAgain() {
        deliver();
    }

    @Then("the caller gets 2xx")
    public void theCallerGets2xx() {
        assertThat(this.response.statusCode()).isBetween(200, 299);
    }

    @Then("no second run is enqueued")
    public void noSecondRunIsEnqueued() {
        assertThat(this.queue.poll(10)).isEmpty();
        JsonNode receipt = this.json.readTree(this.response.body());
        assertThat(receipt.path("queued").isEmpty()).isTrue();
        assertThat(receipt.path("duplicates")).hasSize(1);
    }

    @Given("an Alertmanager v4 payload with a bad token")
    public void anAlertWithABadToken() {
        aWebhookFiring("f00d42");
        this.token = "not-the-" + TOKEN;
    }

    @When("the payload is delivered")
    public void thePayloadIsDelivered() {
        deliver();
    }

    @Then("the caller gets {int}")
    public void theCallerGets(int status) {
        assertThat(this.response.statusCode()).isEqualTo(status);
    }

    @Then("nothing is enqueued")
    public void nothingIsEnqueued() {
        assertThat(this.queue.poll(10)).isEmpty();
        for (Delivery delivery : this.json.readValue(this.body, AlertmanagerPayload.class).deliveries()) {
            assertThat(this.memory.head(SeenDeliveries.work(delivery.key()))).as("the delivery was not marked seen")
                    .isZero();
        }
    }

    /** A webhook whose one alert has been firing since now, so a run of the suite never repeats it. */
    private void aWebhookFiring(String fingerprint) {
        this.queue.poll(100);
        this.path = "/api/intake/alertmanager";
        this.body = """
                {"version":"4","status":"firing","receiver":"factory","alerts":[{"status":"firing",
                 "labels":{"alertname":"ToolLimitHitRepeatedly","tool":"searchRequirements"},
                 "annotations":{"summary":"A tool keeps hitting its cap"},"startsAt":"%s","fingerprint":"%s"}]}
                """.formatted(Instant.now().truncatedTo(ChronoUnit.SECONDS), fingerprint);
    }

    private void deliver() {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + this.path))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + this.token)
                .POST(HttpRequest.BodyPublishers.ofString(this.body))
                .build();
        try {
            this.response = this.http.send(request, HttpResponse.BodyHandlers.ofString());
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not post to " + this.path, ex);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted posting to " + this.path, ex);
        }
    }
}
