package com.davidparry.factory.specmcp.conformance;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** A unit's conventions, the outline of its sources and the lines of one of them, as the server reads them. */
public class SourceSteps {

    private final ConformanceWorld world;

    public SourceSteps(ConformanceWorld world) {
        this.world = world;
    }

    @When("^the sources of unit \"([^\"]+)\" are outlined$")
    public void theSourcesAreOutlined(String unit) {
        this.world.ok("source_outline", Map.of("unit", unit));
    }

    @When("^the sources of unit \"([^\"]+)\" in the package \"([^\"]+)\" are outlined$")
    public void theSourcesInThePackageAreOutlined(String unit, String pkg) {
        this.world.ok("source_outline", Map.of("unit", unit, "packages", List.of(pkg)));
    }

    @When("^the sources of unit \"([^\"]+)\" declaring the type \"([^\"]+)\" are outlined$")
    public void theSourcesDeclaringTheTypeAreOutlined(String unit, String type) {
        this.world.ok("source_outline", Map.of("unit", unit, "types", List.of(type)));
    }

    @Then("^the conventions are for \"([^\"]*)\"$")
    public void theConventionsAreFor(String names) {
        assertThat(map(this.world.report.get("conventions")).keySet())
            .containsExactlyElementsOf(ProjectSteps.list(names));
    }

    @Then("^the outline holds the files \"([^\"]*)\"$")
    public void theOutlineHoldsTheFiles(String paths) {
        assertThat(rows(this.world.report.get("files"))).extracting(file -> file.get("path"))
            .containsExactlyElementsOf(ProjectSteps.list(paths));
    }

    @Then("^the outline shows \"([^\"]+)\" in \"([^\"]+)\" declared as \"([^\"]+)\" on line (\\d+) with the members:$")
    public void theOutlineShowsTheType(String type, String path, String declaration, int line, List<String> members) {
        Map<String, Object> file = rows(this.world.report.get("files")).stream()
            .filter(row -> path.equals(row.get("path"))).findFirst()
            .orElseThrow(() -> new AssertionError("no file " + path + " in " + this.world.report));
        Map<String, Object> shown = rows(file.get("types")).stream().filter(row -> type.equals(row.get("type")))
            .findFirst().orElseThrow(() -> new AssertionError("no type " + type + " in " + file));
        assertThat(shown).containsEntry("declaration", declaration).containsEntry("line", line);
        List<String> listed = new ArrayList<>();
        List.of("fields", "constructors", "methods")
            .forEach(kind -> listed.addAll(CatalogSteps.texts(shown.getOrDefault(kind, List.of()))));
        assertThat(listed).containsExactlyElementsOf(members);
    }

    @When("^lines (\\d+) to (\\d+) of \"([^\"]+)\" in unit \"([^\"]+)\" are read$")
    public void linesAreRead(int from, int to, String path, String unit) {
        this.world.ok("source_read", Map.of("unit", unit, "path", path, "from", from, "to", to));
    }

    @When("^reading \"([^\"]+)\" in unit \"([^\"]+)\" fails$")
    public void readingFails(String path, String unit) {
        this.world.refused("source_read", Map.of("unit", unit, "path", path));
    }

    @Then("^the lines read are:$")
    public void theLinesReadAre(String content) {
        assertThat(this.world.report).containsEntry("content", content + "\n");
    }

    @Then("^the file read has (\\d+) lines$")
    public void theFileReadHasLines(int lines) {
        assertThat(this.world.report).containsEntry("lines", lines);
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
