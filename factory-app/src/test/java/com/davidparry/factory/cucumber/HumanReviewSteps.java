package com.davidparry.factory.cucumber;

import java.time.Duration;
import java.util.UUID;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.web.server.LocalServerPort;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.human.MemoryInbox;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.testsupport.FixtureHumanRules;
import com.davidparry.factory.testsupport.HitlClient;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * A person in the loop, over the HITL API on the application's port: the link a pack's rule sends
 * to a memory inbox, the page it opens, and the answer that decides how the run goes on.
 */
public class HumanReviewSteps {

    private static final Duration WAIT = Duration.ofSeconds(20);

    /** A draft that passes its schema but cites a requirement the board does not hold. */
    private static final String UNKNOWN_REQUIREMENT = "{\"components\":[{\"id\":\"billing\",\"name\":\"Billing\","
            + "\"responsibility\":\"Billing\",\"requirementIds\":[\"AC-9\"]}],\"rationale\":\"a guess\"}";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private FixtureHumanRules rules;

    @Autowired
    private MemoryInbox.Deliveries inbox;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    @LocalServerPort
    private int port;

    private String link;

    private HitlClient.Reply page;

    private HitlClient.Reply reply;

    private HitlClient.Reply accepted;

    private String key;

    private String answer;

    @Before
    @After
    public void askNobody() {
        this.rules.off();
        this.inbox.clear();
    }

    @Given("pack {string} asks a person")
    public void packAsksAPerson(String agent) {
        this.rules.ask(new AgentId(agent));
    }

    @Given("the design model cites a requirement that is not there {int} times")
    public void theDesignModelCitesAMissingRequirement(int times) {
        for (int i = 0; i < times; i++) {
            this.design.respondsWith(UNKNOWN_REQUIREMENT);
        }
    }

    @Then("a link for work {string} reaches inbox {string}")
    public void aLinkReachesInbox(String work, String inbox) {
        WorkId id = new WorkId(work);
        await().atMost(WAIT).untilAsserted(() -> assertThat(this.inbox.all())
                .anySatisfy(kept -> {
                    assertThat(kept.inbox()).isEqualTo(inbox);
                    assertThat(kept.notice().work()).isEqualTo(id);
                    assertThat(kept.notice().link()).isNotEmpty();
                }));
        this.link = this.inbox.link(id).orElseThrow();
        assertThat(this.link).startsWith("http://localhost:5174/r#");
    }

    @When("the person opens the link")
    public void thePersonOpensTheLink() {
        this.page = client().open(HitlClient.token(this.link));
    }

    @Then("the page is open and titled {string}")
    public void thePageIsOpenAndTitled(String title) {
        assertThat(this.page.status()).as(this.page.body().toString()).isEqualTo(200);
        assertThat(this.page.cacheControl()).hasValue("no-store");
        assertThat(this.page.body().path("status").asString()).isEqualTo("open");
        assertThat(this.page.body().path("title").asString()).isEqualTo(title);
    }

    @Then("the page says {string}")
    public void thePageSays(String text) {
        assertThat(this.page.body().path("contentHtml").asString()).contains(text);
    }

    @Then("the page offers {string}")
    public void thePageOffers(String outcomes) {
        assertThat(this.page.body().path("outcomes").valueStream().map(JsonNode::asString).toList())
                .containsExactly(outcomes.split(", "));
    }

    @When("the person answers {string} with the comment {string}")
    public void thePersonAnswersWithTheComment(String outcome, String comment) {
        send("{\"outcome\":\"" + outcome + "\",\"comment\":" + JSON.writeValueAsString(comment) + "}");
    }

    @When("the person answers {string} without a comment")
    @When("the person answers {string}")
    public void thePersonAnswers(String outcome) {
        send("{\"outcome\":\"" + outcome + "\"}");
    }

    @When("the person sends the same answer again")
    public void thePersonSendsTheSameAnswerAgain() {
        this.reply = client().answer(HitlClient.token(this.link), this.key, this.answer);
    }

    @Then("the answer is accepted")
    public void theAnswerIsAccepted() {
        assertThat(this.reply.status()).as(this.reply.body().toString()).isEqualTo(202);
        assertThat(this.reply.body().path("status").asString()).isEqualTo("answered");
        this.accepted = this.reply;
    }

    @Then("the answer stands as it was recorded")
    public void theAnswerStandsAsItWasRecorded() {
        assertThat(this.reply.status()).as(this.reply.body().toString()).isEqualTo(200);
        assertThat(this.reply.body().path("decision")).isEqualTo(this.accepted.body().path("decision"));
    }

    @Then("the answer is refused with {int} {string}")
    public void theAnswerIsRefusedWith(int status, String code) {
        assertThat(this.reply.status()).as(this.reply.body().toString()).isEqualTo(status);
        assertThat(this.reply.code()).isEqualTo(code);
    }

    @Then("the answer is refused with {int} {string} at {string}")
    public void theAnswerIsRefusedAt(int status, String code, String pointer) {
        theAnswerIsRefusedWith(status, code);
        assertThat(this.reply.body().path("errors").findValuesAsString("pointer")).containsExactly(pointer);
    }

    @Then("the run for work {string} becomes {string}")
    public void theRunBecomes(String work, String status) {
        await().atMost(WAIT).untilAsserted(() -> assertThat(state(work).status().code())
                .as("reason: %s", state(work).reason()).isEqualTo(status));
    }

    @Then("the run for work {string} becomes {string} for {string}")
    public void theRunBecomesFor(String work, String status, String reason) {
        theRunBecomes(work, status);
        assertThat(state(work).reason()).isEqualTo(reason);
    }

    @Then("the run for work {string} is still {string}")
    public void theRunIsStill(String work, String status) {
        assertThat(state(work).status().code()).isEqualTo(status);
    }

    @Then("the design model was asked again with the note {string}")
    public void theDesignModelWasAskedAgainWithTheNote(String note) {
        assertThat(this.design.recordedPrompts())
                .anySatisfy(prompt -> assertThat(prompt.getUserMessage().getText())
                        .contains("## Previous attempt\n" + note));
    }

    @Then("the person's decision for work {string} is {string}")
    public void thePersonsDecisionIs(String work, String outcome) {
        RunBoard board = new RunBoard(this.memory, this.codec, new WorkId(work));
        HumanRequest request = board.humanRequests().getLast();
        assertThat(board.decision(request.id())).hasValueSatisfying(decision -> {
            assertThat(decision.outcome()).isEqualTo(outcome);
            assertThat(decision.idempotencyKey()).isEqualTo(this.key);
        });
    }

    private void send(String body) {
        this.key = UUID.randomUUID().toString();
        this.answer = body;
        this.reply = client().answer(HitlClient.token(this.link), this.key, body);
    }

    private RunState state(String work) {
        return new RunBoard(this.memory, this.codec, new WorkId(work)).state().orElseThrow();
    }

    private HitlClient client() {
        return new HitlClient(this.port);
    }
}
