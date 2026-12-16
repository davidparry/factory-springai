package com.davidparry.factory.specmcp.conformance;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Spec;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** A catalog spread over included spec files: reading it merged, adding to it, and writing into it. */
public class IncludeSteps {

    private final ConformanceWorld world;

    public IncludeSteps(ConformanceWorld world) {
        this.world = world;
    }

    @Given("^a working spec with the pending requirement \"([^\"]+)\"$")
    public void aWorkingSpec(String id) {
        Requirement requirement = ConformanceWorld.requirement(id);
        requirement.featureFile = null;
        this.world.edit(ConformanceWorld.SPEC_PATH, spec -> {
            spec.project = "Kata";
            spec.requirements.add(requirement);
        });
    }

    @Given("^the spec file \"([^\"]+)\" lists the include \"([^\"]+)\"$")
    public void theSpecFileListsTheInclude(String path, String include) {
        this.world.edit(path, spec -> spec.includes.add(include));
    }

    @Given("^the spec file \"([^\"]+)\" holds the pending requirement \"([^\"]+)\"$")
    public void theSpecFileHolds(String path, String id) {
        Requirement requirement = ConformanceWorld.requirement(id);
        requirement.featureFile = null;
        this.world.edit(path, spec -> spec.requirements.add(requirement));
    }

    @When("^the spec file \"([^\"]+)\" is included in the catalog$")
    public void theSpecFileIsIncluded(String path) {
        this.world.ok("include_add", Map.of("path", path));
    }

    @Then("^the include of \"([^\"]+)\" under \"([^\"]+)\" is written as created$")
    public void theIncludeIsWrittenAsCreated(String file, String parent) {
        assertThat(this.world.report).containsEntry("file", file).containsEntry("parent", parent)
            .containsEntry("created", true).containsEntry("written", true);
    }

    @Then("^the written spec file \"([^\"]+)\" has (\\d+) requirements$")
    public void theWrittenSpecFileHas(String path, int count) {
        assertThat(this.world.written(path).requirements).hasSize(count);
    }

    @Then("^the written spec lists the include \"([^\"]+)\"$")
    public void theWrittenSpecListsTheInclude(String include) {
        assertThat(this.world.written(ConformanceWorld.SPEC_PATH).includes).contains(include);
    }

    @When("the requirements are listed with their files")
    public void theRequirementsAreListedWithTheirFiles() {
        this.world.ok("list_requirements", Map.of());
    }

    @Then("^(\\d+) requirements are listed with files$")
    public void requirementsAreListedWithFiles(int count) {
        assertThat(listed()).hasSize(count);
    }

    @Then("^requirement \"([^\"]+)\" is listed from \"([^\"]+)\"$")
    public void requirementIsListedFrom(String id, String file) {
        assertThat(listed()).filteredOn(row -> id.equals(row.get("id"))).singleElement()
            .satisfies(row -> assertThat(row.get("file")).isEqualTo(file));
    }

    @When("^a requirement titled \"([^\"]+)\" is drafted into \"([^\"]+)\" with:$")
    public void aRequirementIsDraftedInto(String title, String file, String wording) {
        this.world.ok("requirement_create", draft(title, wording, Map.of("file", file)));
    }

    @Then("^the draft is written as \"([^\"]+)\"$")
    public void theDraftIsWrittenAs(String id) {
        assertThat(this.world.report).containsEntry("id", id).containsEntry("written", true);
    }

    @When("^drafting a requirement titled \"([^\"]+)\" into \"([^\"]+)\" fails with:$")
    public void draftingIntoFails(String title, String file, String wording) {
        this.world.refused("requirement_create", draft(title, wording, Map.of("file", file)));
    }

    @Given("^the persisted TDD phase is \"([^\"]+)\"$")
    public void thePersistedTddPhaseIs(String phase) {
        this.world.write(".spec/state.json", """
                {
                  "instructions": "Run the tests.",
                  "currentSession": "conformance",
                  "sessions": {
                    "conformance": {
                      "startedAt": "2026-01-01T00:00:00Z",
                      "lastActiveAt": "2026-01-01T00:00:00Z",
                      "entries": [{ "timestamp": "2026-01-01T00:00:00Z", "phase": "%s" }]
                    }
                  }
                }
                """.formatted(phase));
    }

    @When("^requirement \"([^\"]+)\" is marked implemented$")
    public void requirementIsMarkedImplemented(String id) {
        this.world.ok("requirement_mark_implemented", Map.of("id", id));
    }

    @When("^marking requirement \"([^\"]+)\" implemented fails$")
    public void markingImplementedFails(String id) {
        this.world.refused("requirement_mark_implemented", Map.of("id", id));
    }

    @Then("the spec file is unchanged")
    public void theSpecFileIsUnchanged() {
        assertThat(this.world.read(ConformanceWorld.SPEC_PATH)).isEqualTo(this.world.specAtStart);
    }

    @Then("^the written spec file \"([^\"]+)\" shows \"([^\"]+)\" as \"([^\"]+)\"$")
    public void theWrittenSpecFileShows(String path, String id, String status) {
        Spec spec = this.world.written(path);
        assertThat(spec.requirements).filteredOn(r -> r.id.equals(id)).singleElement()
            .satisfies(r -> assertThat(r.status).isEqualTo(status));
    }

    @Then("^the mutation error contains \"(.+)\"$")
    public void theMutationErrorContains(String fragment) {
        assertThat(this.world.error).as("a refusal").isNotNull().contains(fragment);
    }

    @Then("^the mutation error is \"(.+)\"$")
    public void theMutationErrorIs(String error) {
        assertThat(this.world.error).isEqualTo(error);
    }

    /**
     * {@code requirement_create}'s arguments for a requirement titled {@code title}: the wording's first line
     * is the story, every other line a criterion.
     */
    static Map<String, Object> draft(String title, String wording, Map<String, Object> more) {
        List<String> lines = new ArrayList<>(wording.strip().lines().map(String::strip).toList());
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("title", title);
        arguments.put("story", lines.removeFirst());
        arguments.put("acceptance_criteria", lines);
        arguments.putAll(more);
        return arguments;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listed() {
        return (List<Map<String, Object>>) this.world.report.get("requirements");
    }
}
