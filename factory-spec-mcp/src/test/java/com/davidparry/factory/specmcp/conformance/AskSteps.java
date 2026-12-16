package com.davidparry.factory.specmcp.conformance;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Question;
import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.rules.Fingerprints;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * An ask and the requirements derived from it: created, decided on, reworded, unlinked and deleted
 * through the tools, then read back from the file and from what the server reports.
 */
public class AskSteps {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final ConformanceWorld world;

    /** The ask the scenario preserved, which the reports are about. */
    private String ask;

    public AskSteps(ConformanceWorld world) {
        this.world = world;
    }

    @Given("^the request \"(.+)\" is preserved as an ask$")
    public void theRequestIsPreserved(String request) {
        this.ask = (String) this.world.ok("requirement_create", Map.of("request", request)).get("id");
    }

    @When("^a requirement titled \"([^\"]+)\" is created under \"([^\"]+)\" with:$")
    public void aRequirementIsCreatedUnder(String title, String parent, String wording) {
        this.world.ok("requirement_create", IncludeSteps.draft(title, wording, Map.of("parent", parent)));
    }

    @When("^a requirement titled \"([^\"]+)\" is created under \"([^\"]+)\" by the user with:$")
    public void aRequirementIsCreatedUnderByTheUser(String title, String parent, String wording) {
        this.world.ok("requirement_create",
                IncludeSteps.draft(title, wording, Map.of("parent", parent, "by", "user")));
    }

    @When("^decisions on \"([^\"]+)\" complete the decomposition$")
    public void decisionsCompleteTheDecomposition(String id) {
        this.world.attempt("requirement_decide", Map.of("id", id, "complete", true));
    }

    @When("^decisions on \"([^\"]+)\" accept proposal \"(\\d+)\" by (the review|the user)$")
    public void decisionsAcceptAProposal(String id, int number, String who) {
        this.world.attempt("requirement_decide", Map.of("id", id, "accept", List.of(number), "by",
                who.equals("the user") ? "user" : "automatic"));
    }

    @When("^decisions on \"([^\"]+)\" confirm coverage automatically$")
    public void decisionsConfirmCoverageAutomatically(String id) {
        this.world.attempt("requirement_decide", Map.of("id", id, "confirmed", true));
    }

    @When("^decisions on \"([^\"]+)\" answer question (\\d+) with \"(.+)\"$")
    public void decisionsAnswerAQuestion(String id, int number, String answer) {
        this.world.attempt("requirement_decide",
                Map.of("id", id, "answers", List.of(Map.of("number", number, "answer", answer))));
    }

    @When("^decisions on \"([^\"]+)\" (reject|exclude) proposal \"(\\d+)\" because \"(.+)\"$")
    public void decisionsWithdrawAProposal(String id, String move, int number, String reason) {
        this.world.attempt("requirement_decide",
                Map.of("id", id, move, List.of(Map.of("number", number, "reason", reason))));
    }

    @When("^the ask \"([^\"]+)\" is decided with no decisions$")
    public void theAskIsDecidedWithNoDecisions(String id) {
        this.world.attempt("requirement_decide", Map.of("id", id));
    }

    @Given("^the ask \"([^\"]+)\" was left the open blocking question \"(.+)\"$")
    public void theAskWasLeftABlockingQuestion(String id, String text) {
        this.world.edit(ConformanceWorld.SPEC_PATH, spec -> {
            Requirement target = spec.requirements.stream().filter(r -> r.id.equals(id)).findFirst().orElseThrow();
            Question question = new Question();
            question.number = target.questions.size() + 1;
            question.text = text;
            question.blocking = true;
            target.questions.add(question);
            target.decomposition.ready = false;
        });
    }

    @When("^requirement \"([^\"]+)\" is deleted$")
    public void requirementIsDeleted(String id) {
        this.world.attempt("requirement_delete", Map.of("id", id));
    }

    @When("^requirement \"([^\"]+)\" is deleted with cascade$")
    public void requirementIsDeletedWithCascade(String id) {
        this.world.attempt("requirement_delete", Map.of("id", id, "cascade", true));
    }

    @When("^requirement \"([^\"]+)\" is unlinked from its ask$")
    public void requirementIsUnlinked(String id) {
        this.world.ok("requirement_update", Map.of("id", id, "unlink", true));
    }

    @When("^requirement \"([^\"]+)\" is retitled \"(.+)\"$")
    public void requirementIsRetitled(String id, String title) {
        this.world.ok("requirement_reword", Map.of("id", id, "title", title));
    }

    @When("^the request of \"([^\"]+)\" is reworded to \"(.+)\"$")
    public void theRequestIsReworded(String id, String request) {
        this.world.ok("requirement_update", Map.of("id", id, "request", request));
    }

    @Given("the written spec is remembered")
    public void theWrittenSpecIsRemembered() {
        this.world.remembered = this.world.read(ConformanceWorld.SPEC_PATH);
    }

    @Then("the written spec is byte for byte what was remembered")
    public void theWrittenSpecIsAsRemembered() {
        assertThat(this.world.read(ConformanceWorld.SPEC_PATH)).isEqualTo(this.world.remembered);
    }

    @Then("^the ask \"([^\"]+)\" preserves the request \"(.+)\"$")
    public void theAskPreservesTheRequest(String id, String request) {
        Requirement target = this.world.writtenRequirement(id);
        assertThat(target.type).isEqualTo(Requirement.ASK);
        assertThat(target.request).isEqualTo(request);
        assertThat(target.title).isNotBlank();
        assertThat(target.story).isNotBlank();
        assertThat(target.acceptanceCriteria).isNotEmpty();
        assertThat(target.status).isEqualTo("pending");
    }

    @Then("^the ask \"([^\"]+)\" derives \"([^\"]*)\"$")
    public void theAskDerives(String id, String ids) {
        Requirement target = this.world.writtenRequirement(id);
        assertThat(target.derived).isEqualTo(ids(ids));
        for (String child : target.derived) {
            Requirement derived = this.world.writtenRequirement(child);
            assertThat(derived.parent).isEqualTo(id);
            assertThat(derived.type).isEqualTo(Requirement.ACTIONABLE);
        }
    }

    @Then("^\"([^\"]+)\" is accepted under \"([^\"]+)\" (by the user|automatically)$")
    public void isAcceptedUnder(String id, String parent, String who) {
        Requirement child = this.world.writtenRequirement(id);
        assertThat(child.parent).isEqualTo(parent);
        assertThat(child.acceptance).as("%s's acceptance", id).isNotNull();
        assertThat(child.acceptance.by())
            .isEqualTo(who.equals("by the user") ? Acceptance.By.USER : Acceptance.By.AUTOMATIC);
        assertThat(child.acceptance.wording()).isEqualTo(Fingerprints.of(child));
    }

    @Then("^\"([^\"]+)\" is not accepted$")
    public void isNotAccepted(String id) {
        assertThat(this.world.writtenRequirement(id).acceptance).isNull();
    }

    @Then("^\"([^\"]+)\" stands on its own$")
    public void standsOnItsOwn(String id) {
        Requirement requirement = this.world.writtenRequirement(id);
        assertThat(requirement.parent).isNull();
        assertThat(requirement.acceptance).isNull();
    }

    @Then("^the ask reports \"([^\"]*)\" accepted$")
    public void theAskReportsAccepted(String ids) {
        assertThat(this.world.askReport(this.ask).get("accepted")).isEqualTo(ids(ids));
    }

    @Then("^the ask reports proposals? \"([^\"]*)\" as (pending|rejected|excluded)$")
    public void theAskReportsProposals(String numbers, String status) {
        List<Integer> expected = ids(numbers).stream().map(Integer::valueOf).toList();
        assertThat(this.world.askReport(this.ask).get(status)).isEqualTo(expected);
    }

    @Then("^the ask \"([^\"]+)\" is (open|complete)( and confirmed)?$")
    public void theAskIs(String id, String state, String confirmed) {
        Decomposition decomposition = this.world.writtenRequirement(id).decomposition;
        assertThat(decomposition.state).isEqualTo(
                state.equals("open") ? Decomposition.State.OPEN : Decomposition.State.COMPLETE);
        assertThat(decomposition.confirmed).isEqualTo(confirmed != null);
    }

    @Then("^the ask \"([^\"]+)\" is (ready|not ready)$")
    public void theAskIsReady(String id, String state) {
        boolean ready = state.equals("ready");
        Map<String, Object> shown = this.world.shown(id);
        assertThat(shown.get("ready")).as("reasons: %s", shown.get("reasons")).isEqualTo(ready);
        assertThat(this.world.writtenRequirement(id).decomposition.ready).as("the ready the file records")
            .isEqualTo(ready);
    }

    @Then("^an ask reason contains \"(.+)\"$")
    public void anAskReasonContains(String fragment) {
        Object reasons = this.world.shown(this.ask).get("reasons");
        assertThat(reasons).as("reasons").isNotNull();
        assertThat(CatalogSteps.texts(reasons)).anyMatch(reason -> reason.contains(fragment));
    }

    @Then("^the ask \"([^\"]+)\" has an open (blocking )?question containing \"(.+)\"$")
    public void theAskHasAnOpenQuestion(String id, String blocking, String text) {
        Question question = this.world.writtenRequirement(id).questions.stream()
            .filter(q -> q.text.contains(text)).findFirst()
            .orElseThrow(() -> new AssertionError("no question containing " + text));
        assertThat(question.answer).isNull();
        assertThat(question.blocking).isEqualTo(blocking != null);
        assertThat(JSON.writeValueAsString(this.world.askReport(id).get("openQuestions"))).contains(text);
    }

    @Then("^the ask \"([^\"]+)\" has no open question$")
    public void theAskHasNoOpenQuestion(String id) {
        assertThat(this.world.writtenRequirement(id).questions).allMatch(q -> q.answer != null);
    }

    @Then("^the written requirement \"([^\"]+)\" is absent$")
    public void theWrittenRequirementIsAbsent(String id) {
        assertThat(this.world.written(ConformanceWorld.SPEC_PATH).requirements).noneMatch(r -> r.id.equals(id));
    }

    @Then("^the written spec has (\\d+) requirements?$")
    public void theWrittenSpecHas(int count) {
        assertThat(this.world.written(ConformanceWorld.SPEC_PATH).requirements).hasSize(count);
    }

    @Then("the written spec validates clean")
    public void theWrittenSpecValidatesClean() {
        Map<String, Object> report = this.world.ok("validate_spec", Map.of());
        assertThat(report.get("valid")).as("issues: %s", report.get("issues")).isEqualTo(true);
    }

    @Then("^the written requirement \"([^\"]+)\" carries no ask field$")
    public void theWrittenRequirementCarriesNoAskField(String id) {
        Map<String, Object> document = JSON.readValue(this.world.read(ConformanceWorld.SPEC_PATH),
                new TypeReference<Map<String, Object>>() {
                });
        @SuppressWarnings("unchecked")
        Map<String, Object> row = ((List<Map<String, Object>>) document.get("requirements")).stream()
            .filter(r -> id.equals(r.get("id"))).findFirst().orElseThrow();
        assertThat(row).doesNotContainKeys("type", "request", "parent", "derived", "decomposition", "acceptance",
                "proposals", "questions");
    }

    @Then("^the next step contains \"(.+)\"$")
    public void theNextStepContains(String fragment) {
        assertThat((String) this.world.report.get("nextStep")).contains(fragment);
    }

    private static List<String> ids(String list) {
        return list.isBlank() ? List.of() : Arrays.stream(list.split(",")).map(String::strip).toList();
    }
}
