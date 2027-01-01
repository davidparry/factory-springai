package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectReadsTest {

    private static final String CUCUMBER_POM = """
            <project>
              <dependencies>
                <dependency><groupId>io.cucumber</groupId><artifactId>cucumber-java</artifactId></dependency>
              </dependencies>
            </project>
            """;

    private static final String STEPS = "class Steps { @Given(\"a cart\") void cart() {} }";

    private static final String FEATURE = "Feature: Pay\n  Scenario: By card\n    Given a cart\n    When I pay\n";

    @TempDir
    Path dir;

    @Test
    void theRootAndAnEmptyPhaseLogAreReported() {
        Project project = new Project(this.dir);
        assertThat(project.ok("project_root", Map.of())).containsEntry("root", project.root.toString())
            .containsEntry("nextStep", "Call list_requirements to see the backlog at this root.");
        assertThat(project.ok("get_tdd_state", Map.of())).containsEntry("phase", "START")
            .containsEntry("entries", List.of());
    }

    @Test
    void aRootWithoutABuildHasNoUnitsAndNoCucumberUnitToMatch() {
        Project project = new Project(this.dir);
        Map<String, Object> inspection = project.ok("project_inspect", Map.of());
        assertThat(inspection).containsEntry("units", List.of());
        assertThat(inspection.get("git")).asInstanceOf(InstanceOfAssertFactories.MAP).containsEntry("repository", false)
            .containsEntry("branch", null);
        assertThat(inspection.get("nextStep")).asString().startsWith("No build file was found at this root");
        assertThat(project.refused("step_definitions_find", Map.of())).isEqualTo("Name the unit: step definitions "
                + "are matched one unit at a time, and the Cucumber JVM units here are [].");
    }

    @Test
    void theOneCucumberUnitIsMatchedUnlessAnotherIsNamed() {
        Project project = new Project(this.dir).text("pom.xml", CUCUMBER_POM)
            .text("src/test/java/Steps.java", STEPS)
            .text("src/test/resources/features/pay.feature", FEATURE);
        Map<String, Object> steps = project.ok("step_definitions_find", Map.of());
        assertThat(steps).containsEntry("unit", ".").containsEntry("definitions", 1).containsEntry("steps", 2)
            .containsEntry("missing", List.of(Map.of("feature", "src/test/resources/features/pay.feature",
                    "scenario", "By card", "step", "I pay")));
        assertThat(project.ok("step_definitions_find",
                Map.of("unit", ".", "features", List.of("src/test/resources/features/other.feature"))))
            .containsEntry("steps", 0);
        assertThat(project.refused("step_definitions_find", Map.of("unit", "web")))
            .isEqualTo("No unit 'web' at this root. The units are [.]; call project_inspect to see them.");
    }

    @Test
    void twoCucumberUnitsMustBeNamed() {
        Project project = new Project(this.dir).text("core/pom.xml", CUCUMBER_POM).text("web/pom.xml", CUCUMBER_POM)
            .text("web/src/test/java/Steps.java", STEPS)
            .text("web/src/test/resources/features/pay.feature", FEATURE);
        assertThat(project.refused("step_definitions_find", Map.of())).isEqualTo("Name the unit: step definitions "
                + "are matched one unit at a time, and the Cucumber JVM units here are [core, web].");
        assertThat(project.ok("step_definitions_find", Map.of("unit", "web"))).containsEntry("steps", 2);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> units = (List<Map<String, Object>>) project.ok("project_inspect", Map.of())
            .get("units");
        assertThat(units).extracting(unit -> unit.get("id")).containsExactly("core", "web");
    }

    @Test
    void aUnitsSourcesAreOutlinedAndTheirLinesRead() {
        Project project = new Project(this.dir).text("pom.xml", CUCUMBER_POM).text("src/test/java/Steps.java", STEPS)
            .text("src/main/java/Cart.java", "class Cart {}\n");

        Map<String, Object> outline = project.ok("source_outline", Map.of("unit", ".", "types", List.of("Steps")));
        assertThat(outline).containsEntry("unit", ".").containsEntry("omitted", 0);
        assertThat(outline.get("conventions")).asInstanceOf(InstanceOfAssertFactories.MAP).containsKeys("java",
                "cucumber-jvm");
        assertThat(outline.get("files")).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly(Map.of("path",
                "src/test/java/Steps.java", "language", "java", "types", List.of(Map.of("type", "Steps", "kind",
                        "class", "line", 1, "declaration", "class Steps", "methods",
                        List.of("1: @Given(\"a cart\") void cart()")))));
        assertThat(project.ok("source_outline", Map.of("unit", ".")))
            .extractingByKey("files", InstanceOfAssertFactories.LIST).hasSize(2);
        assertThat(project.ok("source_read", Map.of("unit", ".", "path", "src/test/java/Steps.java", "from", 1,
                "to", 1))).containsEntry("content", STEPS + "\n").containsEntry("to", 1);
        assertThat(project.ok("source_read", Map.of("unit", ".", "path", "pom.xml"))).containsEntry("from", 1)
            .containsEntry("lines", 5);
        assertThat(project.refused("source_read", Map.of("unit", ".", "path", ".spec/state.json")))
            .startsWith(".spec/state.json is not a file source_read reads");
        assertThat(project.refused("source_read", Map.of("unit", "."))).isEqualTo("missing field `path`");
        assertThat(project.refused("source_outline", Map.of())).isEqualTo("missing field `unit`");
        assertThat(project.refused("source_outline", Map.of("unit", "web")))
            .isEqualTo("No unit 'web' at this root. The units are [.]; call project_inspect to see them.");
    }

    @Test
    void theSecurityScanReportsTheProjectRoot() {
        Project project = new Project(this.dir);

        Map<String, Object> report = project.ok("security_inspect", Map.of());

        assertThat(report).containsKeys("summary", "findings");
        assertThat(report.get("summary")).asString().startsWith("Scanned ");
    }
}
