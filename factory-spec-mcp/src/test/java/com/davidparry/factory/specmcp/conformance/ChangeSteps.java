package com.davidparry.factory.specmcp.conformance;

import java.util.List;
import java.util.Map;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The tools that change the project: a recipe's setup, scenarios, test sources, stubs, stub methods on a type
 * that exists, and the test run.
 */
public class ChangeSteps {

    private final ConformanceWorld world;

    public ChangeSteps(ConformanceWorld world) {
        this.world = world;
    }

    @When("^the recipe \"([^\"]+)\" is applied to unit \"([^\"]+)\"$")
    public void theRecipeIsApplied(String recipe, String unit) {
        this.world.ok("test_setup_apply", Map.of("unit", unit, "recipe", recipe));
    }

    @Then("^the setup changed \"([^\"]*)\"$")
    public void theSetupChanged(String files) {
        assertThat(CatalogSteps.texts(this.world.report.get("changed"))).containsExactlyElementsOf(ProjectSteps.list(files));
    }

    @When("^the feature file \"([^\"]+)\" is created for \"([^\"]+)\"$")
    public void theFeatureFileIsCreated(String path, String name) {
        this.world.ok("feature_create", Map.of("path", path, "name", name));
    }

    @When("^the scenario \"([^\"]+)\" for \"([^\"]+)\" is added to \"([^\"]+)\" with the steps:$")
    public void theScenarioIsAdded(String name, String req, String feature, List<String> steps) {
        this.world.ok("scenario_add", Map.of("feature", feature, "req", req, "name", name, "steps", steps));
    }

    @When("^adding the scenario \"([^\"]+)\" for \"([^\"]+)\" to \"([^\"]+)\" with the step \"([^\"]+)\" fails$")
    public void addingTheScenarioFails(String name, String req, String feature, String step) {
        this.world.refused("scenario_add", Map.of("feature", feature, "req", req, "name", name, "steps", List.of(step)));
    }

    @When("^the scenario \"([^\"]+)\" in \"([^\"]+)\" is retagged \"([^\"]+)\"$")
    public void theScenarioIsRetagged(String name, String feature, String req) {
        this.world.ok("scenario_update", Map.of("feature", feature, "name", name, "req", req));
    }

    @When("^the scenario \"([^\"]+)\" is deleted from \"([^\"]+)\"$")
    public void theScenarioIsDeleted(String name, String feature) {
        this.world.ok("scenario_delete", Map.of("feature", feature, "name", name));
    }

    @When("^the test source \"([^\"]+)\" of unit \"([^\"]+)\" is written as:$")
    public void theTestSourceIsWritten(String path, String unit, String content) {
        this.world.ok("test_source_write", Map.of("unit", unit, "path", path, "content", content + "\n"));
    }

    @When("^writing the test source \"([^\"]+)\" of unit \"([^\"]+)\" fails$")
    public void writingTheTestSourceFails(String path, String unit) {
        this.world.refused("test_source_write", Map.of("unit", unit, "path", path, "content", "<project/>\n"));
    }

    @When("^the class stub \"([^\"]+)\" of unit \"([^\"]+)\" is written with the method \"([^\"]+)\" taking "
            + "\"(\\S+) (\\S+)\" and returning \"([^\"]+)\"$")
    public void theClassStubIsWritten(String type, String unit, String method, String parameterType, String parameter,
            String returns) {
        this.world.ok("stub_write", Map.of("unit", unit, "type", type, "methods", List.of(Map.of("name", method,
                "parameters", List.of(Map.of("type", parameterType, "name", parameter)), "returns", returns))));
    }

    @When("^writing the class stub \"([^\"]+)\" of unit \"([^\"]+)\" fails$")
    public void writingTheClassStubFails(String type, String unit) {
        this.world.refused("stub_write", Map.of("unit", unit, "type", type));
    }

    @When("^the method \"([^\"]+)\" returning \"([^\"]+)\" is added to \"([^\"]+)\" of unit \"([^\"]+)\"$")
    public void theMethodIsAdded(String method, String returns, String type, String unit) {
        this.world.ok("stub_methods_add", Map.of("unit", unit, "type", type, "methods",
                List.of(Map.of("name", method, "returns", returns))));
    }

    @When("^adding the method \"([^\"]+)\" to \"([^\"]+)\" of unit \"([^\"]+)\" fails$")
    public void addingTheMethodFails(String method, String type, String unit) {
        this.world.refused("stub_methods_add", Map.of("unit", unit, "type", type, "methods",
                List.of(Map.of("name", method))));
    }

    @When("^the tests of unit \"([^\"]+)\" are run$")
    public void theTestsAreRun(String unit) {
        this.world.ok("run_tests", Map.of("unit", unit));
    }

    @Then("^the run status is \"([^\"]+)\"$")
    public void theRunStatusIs(String status) {
        assertThat(this.world.report).containsEntry("status", status);
    }

    @Then("^the project file \"([^\"]+)\" reads:$")
    public void theProjectFileReads(String path, String content) {
        assertThat(this.world.read(path)).isEqualTo(content + "\n");
    }

    @Then("^the project file \"([^\"]+)\" contains:$")
    public void theProjectFileContains(String path, String fragment) {
        assertThat(this.world.read(path)).contains(fragment);
    }
}
