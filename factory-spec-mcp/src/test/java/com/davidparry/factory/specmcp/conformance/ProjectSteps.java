package com.davidparry.factory.specmcp.conformance;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** The project's build and test frameworks, its step definitions and its test-driven phase, as the server reads them. */
public class ProjectSteps {

    private final ConformanceWorld world;

    public ProjectSteps(ConformanceWorld world) {
        this.world = world;
    }

    @Given("^a project file \"([^\"]+)\" containing:$")
    public void aProjectFile(String path, String content) {
        this.world.write(path, content + "\n");
    }

    @When("the project is inspected")
    public void theProjectIsInspected() {
        this.world.ok("project_inspect", Map.of());
    }

    @When("the step definitions are matched")
    public void theStepDefinitionsAreMatched() {
        this.world.ok("step_definitions_find", Map.of());
    }

    @When("the TDD state is read")
    public void theTddStateIsRead() {
        this.world.ok("get_tdd_state", Map.of());
    }

    @Then("^the project has (\\d+) units?$")
    public void theProjectHasUnits(int count) {
        assertThat(rows(this.world.report.get("units"))).hasSize(count);
    }

    @Then("^unit \"([^\"]+)\" is built by \"([^\"]+)\" in the \"([^\"]+)\" ecosystem$")
    public void unitIsBuiltBy(String id, String file, String ecosystem) {
        assertThat(unit(id)).containsEntry("ecosystem", ecosystem);
        assertThat(map(unit(id).get("build"))).containsEntry("file", file);
    }

    @Then("^unit \"([^\"]+)\" runs the unit framework \"([^\"]+)\"$")
    public void unitRunsTheUnitFramework(String id, String framework) {
        assertThat(rows(map(unit(id).get("frameworks")).get("unit")))
            .filteredOn(found -> framework.equals(found.get("id"))).singleElement()
            .satisfies(found -> assertThat(found).containsEntry("wired", true));
    }

    @Then("^unit \"([^\"]+)\" has the gaps \"([^\"]*)\"$")
    public void unitHasTheGaps(String id, String gaps) {
        assertThat(CatalogSteps.texts(unit(id).get("gaps"))).containsExactlyElementsOf(list(gaps));
    }

    @Then("^unit \"([^\"]+)\" is offered the recipes \"([^\"]*)\"$")
    public void unitIsOfferedTheRecipes(String id, String recipes) {
        assertThat(CatalogSteps.texts(unit(id).get("recipes"))).containsExactlyElementsOf(list(recipes));
    }

    @Then("^unit \"([^\"]+)\" has the base package \"([^\"]+)\"$")
    public void unitHasTheBasePackage(String id, String basePackage) {
        assertThat(unit(id)).containsEntry("basePackage", basePackage);
    }

    @Then("^(\\d+) steps? (?:is|are) missing$")
    public void stepsAreMissing(int count) {
        assertThat(rows(this.world.report.get("missing"))).hasSize(count);
    }

    @Then("^the step \"([^\"]+)\" of scenario \"([^\"]+)\" is missing$")
    public void theStepIsMissing(String step, String scenario) {
        assertThat(rows(this.world.report.get("missing")))
            .anySatisfy(row -> assertThat(row).containsEntry("step", step).containsEntry("scenario", scenario));
    }

    @Then("^the phase is \"([^\"]+)\"$")
    public void thePhaseIs(String phase) {
        assertThat(this.world.report).containsEntry("phase", phase);
    }

    private Map<String, Object> unit(String id) {
        return rows(this.world.report.get("units")).stream().filter(unit -> id.equals(unit.get("id"))).findFirst()
            .orElseThrow(() -> new AssertionError("no unit " + id + " in " + this.world.report));
    }

    static List<String> list(String items) {
        return items.isBlank() ? List.of() : Arrays.stream(items.split(",")).map(String::strip).toList();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rows(Object value) {
        return (List<Map<String, Object>>) value;
    }
}
