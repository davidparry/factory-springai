package com.davidparry.factory.specmcp.conformance;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.Requirement;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** Validating, listing, showing and refining the requirements of a spec the scenario describes. */
public class CatalogSteps {

    private final ConformanceWorld world;

    public CatalogSteps(ConformanceWorld world) {
        this.world = world;
    }

    @After
    public void removeTheProject() throws IOException {
        this.world.close();
    }

    @Given("^a valid pending requirement \"([^\"]+)\"$")
    public void aValidPendingRequirement(String id) {
        this.world.describe(ConformanceWorld.requirement(id), true);
    }

    @Given("^another valid pending requirement with the same id \"([^\"]+)\"$")
    public void anotherWithTheSameId(String id) {
        this.world.describe(ConformanceWorld.requirement(id), false);
    }

    @Given("^a pending requirement \"([^\"]+)\" with criterion \"(.+)\"$")
    public void aPendingRequirementWithCriterion(String id, String criterion) {
        Requirement requirement = ConformanceWorld.requirement(id);
        requirement.acceptanceCriteria = List.of(criterion);
        this.world.describe(requirement, true);
    }

    @Given("^a valid pending requirement \"([^\"]+)\" whose feature file is missing from disk$")
    public void aPendingRequirementWithoutItsFeatureFile(String id) {
        this.world.describe(ConformanceWorld.requirement(id), false);
    }

    @Given("^an implemented requirement \"([^\"]+)\" whose feature file is missing from disk$")
    public void anImplementedRequirementWithoutItsFeatureFile(String id) {
        this.world.describe(implemented(id), false);
    }

    @Given("^an implemented requirement \"([^\"]+)\" with no scenario tagged in its feature file$")
    public void anImplementedRequirementUntagged(String id) {
        this.world.describe(implemented(id), true);
    }

    @Given("^an implemented requirement \"([^\"]+)\" with a scenario tagged in its feature file$")
    public void anImplementedRequirementTagged(String id) {
        this.world.describe(implemented(id), true);
        this.world.tag(id);
    }

    private static Requirement implemented(String id) {
        Requirement requirement = ConformanceWorld.requirement(id);
        requirement.status = "implemented";
        return requirement;
    }

    @When("^the spec (?:on disk )?is validated$")
    public void theSpecIsValidated() {
        this.world.ok("validate_spec", Map.of());
    }

    @Then("the spec is valid")
    public void theSpecIsValid() {
        assertThat(this.world.report.get("valid")).as("issues: %s", this.world.report.get("issues")).isEqualTo(true);
    }

    @Then("the spec is invalid")
    public void theSpecIsInvalid() {
        assertThat(this.world.report.get("valid")).isEqualTo(false);
    }

    @Then("^an issue is \"(.+)\"$")
    public void anIssueIs(String issue) {
        assertThat(texts(this.world.report.get("issues"))).contains(issue);
    }

    @Then("^an issue contains \"(.+)\"$")
    public void anIssueContains(String fragment) {
        assertThat(texts(this.world.report.get("issues"))).anyMatch(issue -> issue.contains(fragment));
    }

    @Then("the next step advises writing the Gherkin scenario")
    public void theNextStepAdvisesTheScenario() {
        assertThat(nextStep()).startsWith("The spec is valid.");
    }

    @Then("the next step advises requirement_reword and re-validating")
    public void theNextStepAdvisesFixing() {
        assertThat(nextStep()).contains("requirement_reword", "validate_spec again");
    }

    @When("the requirements are listed")
    public void theRequirementsAreListed() {
        this.world.ok("list_requirements", Map.of());
    }

    @Then("^(\\d+) requirements are listed$")
    public void requirementsAreListed(int count) {
        assertThat(listed()).hasSize(count);
    }

    @Then("^the listing has \"([^\"]+)\" titled \"([^\"]+)\" with status \"([^\"]+)\"$")
    public void theListingHas(String id, String title, String status) {
        assertThat(listed()).contains(Map.of("id", id, "title", title, "status", status, "file",
                ConformanceWorld.SPEC_PATH));
    }

    @Then("^the listing puts \"([^\"]+)\" in \"([^\"]+)\"$")
    public void theListingPuts(String id, String file) {
        assertThat(listed()).filteredOn(row -> id.equals(row.get("id"))).singleElement()
            .satisfies(row -> assertThat(row.get("file")).isEqualTo(file));
    }

    @When("^the requirement \"([^\"]+)\" is shown$")
    public void theRequirementIsShown(String id) {
        this.world.ok("get_requirement", Map.of("id", id));
    }

    @When("^showing the requirement \"([^\"]+)\" fails$")
    public void showingTheRequirementFails(String id) {
        this.world.refused("get_requirement", Map.of("id", id));
    }

    @Then("^the shown requirement has id \"([^\"]+)\" and status \"([^\"]+)\"$")
    public void theShownRequirementHas(String id, String status) {
        assertThat(this.world.report).containsEntry("id", id).containsEntry("status", status);
    }

    @Then("^the shown requirement points at steps \"([^\"]+)\", tests \"([^\"]+)\", and production \"([^\"]+)\"$")
    public void theShownRequirementPointsAt(String steps, String tests, String production) {
        assertThat(this.world.report).containsEntry("stepDefinitions", steps).containsEntry("testLocation", tests)
            .containsEntry("productionLocation", production);
    }

    @Then("^the shown feature location is \"([^\"]+)\"$")
    public void theShownFeatureLocationIs(String location) {
        assertThat(this.world.report).containsEntry("featureLocation", location);
    }

    @Then("^the shown workflow hint mentions \"(.+)\"$")
    public void theShownWorkflowHintMentions(String fragment) {
        assertThat((String) this.world.report.get("workflowHint")).contains(fragment);
    }

    @Then("^the spec reading error is \"(.+)\"$")
    public void theSpecReadingErrorIs(String error) {
        assertThat(this.world.error).isEqualTo(error);
    }

    @Given("^a requirement \"([^\"]+)\" with story \"(.+)\"$")
    public void aRequirementWithStory(String id, String story) {
        Requirement requirement = ConformanceWorld.requirement(id);
        requirement.story = story;
        requirement.acceptanceCriteria.clear();
        this.world.describe(requirement, true);
    }

    @Given("^the requirement has criterion \"(.+)\"$")
    public void theRequirementHasCriterion(String criterion) {
        this.world.described().acceptanceCriteria.add(criterion);
    }

    @Given("^the requirement \"([^\"]+)\" is reworded with the story \"(.+)\"$")
    public void theRequirementIsReworded(String id, String story) {
        this.world.ok("requirement_reword", Map.of("id", id, "story", story));
    }

    @When("^the requirement \"([^\"]+)\" is refined$")
    public void theRequirementIsRefined(String id) {
        this.world.ok("refine_requirement", Map.of("id", id));
    }

    @Then("the requirement is clean")
    public void theRequirementIsClean() {
        assertThat(this.world.report.get("clean")).as("findings: %s", this.world.report.get("findings"))
            .isEqualTo(true);
    }

    @Then("the requirement is not clean")
    public void theRequirementIsNotClean() {
        assertThat(this.world.report.get("clean")).isEqualTo(false);
    }

    @Then("^there are (\\d+) findings$")
    public void thereAreFindings(int count) {
        assertThat(texts(this.world.report.get("findings"))).hasSize(count);
    }

    @Then("^a finding is \"(.+)\"$")
    public void aFindingIs(String finding) {
        assertThat(texts(this.world.report.get("findings"))).contains(finding);
    }

    @Then("the next step advises confirming the wording with the developer")
    public void theNextStepAdvisesConfirming() {
        assertThat(nextStep()).startsWith("The wording reads clean.");
    }

    @Then("the next step advises requirement_reword and iterating")
    public void theNextStepAdvisesRewording() {
        assertThat(nextStep()).contains("requirement_reword", "refine_requirement again");
    }

    private String nextStep() {
        return (String) this.world.report.get("nextStep");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listed() {
        return (List<Map<String, Object>>) this.world.report.get("requirements");
    }

    @SuppressWarnings("unchecked")
    static List<String> texts(Object value) {
        return (List<String>) value;
    }
}
