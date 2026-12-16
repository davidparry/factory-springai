package com.davidparry.factory.specmcp.conformance;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** The project's feature files, listed and read as a plain structure. */
public class FeatureSteps {

    private final ConformanceWorld world;

    public FeatureSteps(ConformanceWorld world) {
        this.world = world;
    }

    @Given("^a project feature file \"([^\"]+)\" containing:$")
    public void aProjectFeatureFile(String path, String content) {
        this.world.write(path, content + "\n");
    }

    @When("the features are listed")
    public void theFeaturesAreListed() {
        this.world.features();
    }

    @When("^the feature \"([^\"]+)\" is read$")
    public void theFeatureIsRead(String path) {
        this.world.ok("feature_read", Map.of("path", path));
    }

    @When("^reading the feature \"([^\"]+)\" fails$")
    public void readingTheFeatureFails(String path) {
        this.world.refused("feature_read", Map.of("path", path));
    }

    @When("listing the features fails")
    public void listingTheFeaturesFails() {
        this.world.refused("feature_list", Map.of());
    }

    @Then("^(\\d+) features? (?:is|are) listed$")
    public void featuresAreListed(int count) {
        assertThat(this.world.featureList).hasSize(count);
    }

    @Then("^the listing shows \"([^\"]+)\" named \"([^\"]+)\" with (\\d+) scenarios$")
    public void theListingShows(String path, String name, int scenarios) {
        assertThat(this.world.featureList).filteredOn(summary -> path.equals(summary.get("path"))).singleElement()
            .satisfies(summary -> assertThat(summary).containsEntry("name", name)
                .containsEntry("scenarioCount", scenarios));
    }

    @Then("^the feature is tagged \"([^\"]+)\"$")
    public void theFeatureIsTagged(String tag) {
        assertThat(CatalogSteps.texts(this.world.report.get("tags"))).contains(tag);
    }

    @Then("^scenario \"([^\"]+)\" is tagged \"([^\"]+)\"$")
    public void theScenarioIsTagged(String name, String tag) {
        assertThat(CatalogSteps.texts(scenario(name).get("tags"))).contains(tag);
    }

    @Then("^scenario \"([^\"]+)\" has step \"(.+)\"$")
    public void theScenarioHasStep(String name, String step) {
        assertThat(CatalogSteps.texts(scenario(name).get("steps"))).contains(step);
    }

    /** Every tag the feature or one of its scenarios carries, each once, the feature's first. */
    @Then("^the feature carries the tags \"([^\"]+)\"$")
    public void theFeatureCarriesTheTags(String tags) {
        List<String> all = new ArrayList<>(CatalogSteps.texts(this.world.report.get("tags")));
        scenarios().forEach(scenario -> CatalogSteps.texts(scenario.get("tags")).stream()
            .filter(tag -> !all.contains(tag)).forEach(all::add));
        assertThat(all).containsExactly(tags.split(", "));
    }

    @Then("^the feature error is \"(.+)\"$")
    public void theFeatureErrorIs(String error) {
        assertThat(this.world.error).isEqualTo(error);
    }

    @Then("^the feature error contains \"(.+)\"$")
    public void theFeatureErrorContains(String fragment) {
        assertThat(this.world.error).as("a refusal").isNotNull().contains(fragment);
    }

    private Map<String, Object> scenario(String name) {
        return scenarios().stream().filter(scenario -> name.equals(scenario.get("name"))).findFirst()
            .orElseThrow(() -> new AssertionError("no scenario " + name + " in " + this.world.report));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> scenarios() {
        return (List<Map<String, Object>>) this.world.report.get("scenarios");
    }
}
