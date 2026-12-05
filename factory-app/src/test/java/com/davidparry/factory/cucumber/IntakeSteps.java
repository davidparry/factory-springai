package com.davidparry.factory.cucumber;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.admin.RunTokenFilter;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunIntake;
import com.davidparry.factory.domain.run.SeenDeliveries;
import com.davidparry.factory.intake.AlertmanagerPayload;
import com.davidparry.factory.intake.Delivery;
import com.davidparry.factory.intake.IntakeController;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Work that arrives as an application event or an Alertmanager webhook, through the intake's
 * controller and the run token's filter, over this application's queue and board store. The intake
 * is off in this application, so nothing drains its queue and each scenario reads the queue itself.
 * The deployment is Grace Hopper's, so she owns the runs alerts start.
 */
public class IntakeSteps {

    private static final String TOKEN = "intake-scenarios";

    private static final String REQUIREMENTS = "Refund a duplicate charge. AC-1: the refund is in the charge's currency.";

    @Autowired
    private RunIntake queue;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private RunDriver driver;

    @Autowired
    private JsonMapper json;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    private MockMvc mvc;

    private String path;

    private String body;

    private String token = TOKEN;

    private WorkId work;

    private long headBefore;

    private int modelCallsBefore;

    private MockHttpServletResponse response;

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
    public void theEventIsReceived() throws Exception {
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
    public void anAlertHasAlreadyBeenHandled(String fingerprint) throws Exception {
        aWebhookFiring(fingerprint);
        deliver();
        theCallerGets2xx();
        assertThat(this.queue.poll(10)).as("the first delivery was queued").singleElement()
                .satisfies(message -> assertThat(message.work().value()).startsWith("alert-" + fingerprint + "-"));
    }

    @When("the same payload is delivered again")
    public void theSamePayloadIsDeliveredAgain() throws Exception {
        deliver();
    }

    @Then("the caller gets 2xx")
    public void theCallerGets2xx() {
        assertThat(this.response.getStatus()).isBetween(200, 299);
    }

    @Then("no second run is enqueued")
    public void noSecondRunIsEnqueued() throws Exception {
        assertThat(this.queue.poll(10)).isEmpty();
        JsonNode receipt = this.json.readTree(this.response.getContentAsString());
        assertThat(receipt.path("queued").isEmpty()).isTrue();
        assertThat(receipt.path("duplicates")).hasSize(1);
    }

    @Given("an Alertmanager v4 payload with a bad token")
    public void anAlertWithABadToken() {
        aWebhookFiring("f00d42");
        this.token = "not-the-" + TOKEN;
    }

    @When("the payload is delivered")
    public void thePayloadIsDelivered() throws Exception {
        deliver();
    }

    @Then("the caller gets {int}")
    public void theCallerGets(int status) {
        assertThat(this.response.getStatus()).isEqualTo(status);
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

    private void deliver() throws Exception {
        this.response = mvc().perform(post(this.path).contentType("application/json").content(this.body)
                .header("Authorization", "Bearer " + this.token)).andReturn().getResponse();
    }

    private MockMvc mvc() {
        if (this.mvc == null) {
            MockEnvironment environment = new MockEnvironment();
            environment.setProperty("factory.runs.token", TOKEN);
            IntakePump pump = new IntakePump(this.queue, this.memory, this.driver, "Grace Hopper");
            this.mvc = MockMvcBuilders
                    .standaloneSetup(new IntakeController(pump, new SeenDeliveries(this.memory), this.queue))
                    .setMessageConverters(new JacksonJsonHttpMessageConverter(this.json))
                    .addFilters(new RunTokenFilter(environment))
                    .build();
        }
        return this.mvc;
    }
}
