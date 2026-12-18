package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.features.ProjectFeatures;
import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StepMatcherTest {

    private static final Signatures SIGNATURES = Signatures.load();

    private static final String STEPS = """
            package com.shop.steps;

            public class CartSteps {

                @ParameterType("red|green")
                public Color color(String name) {
                    return Color.valueOf(name);
                }

                @ParameterType(value = "\\\\d+ items")
                public static Count count(String text) {
                    return new Count(text);
                }

                @ParameterType("blue")
                public Color color(String name) {
                    return Color.BLUE;
                }

                @Given("a cart with {int} items")
                public void cart(int items) {
                }

                @When("^I pay with (\\\\w+)$")
                public void pay(String method) {
                }

                @Then(value = "the {color} light shows")
                public void light(Color color) {
                }

                @And("a broken {unknown} step")
                public void broken() {
                }

                @But("it says \\"done\\"")
                public void says() {
                }
            }
            """;

    private static final String CART = """
            Feature: Cart

              Background:
                Given a cart with 3 items

              Scenario: Pay
                When I pay with card
                Then the red light shows
                But it says "done"

              Scenario Outline: Lights
                Then the <colour> light shows

                Examples:
                  | colour |
                  | green  |
                  | blue   |

              Scenario: Missing
                Given nothing is defined
            """;

    @TempDir
    Path dir;

    private static Unit unit(String id, Ecosystem ecosystem, List<String> languages) {
        return new Unit(id, id, ecosystem, new Unit.Build(id + "/pom.xml", ".", null, null, List.of()),
                new Unit.Code(languages, null, null, List.of(), List.of(), List.of(), 0, 0), List.of(),
                new Unit.Paths(List.of(), List.of(id + "/src/test/java"), List.of(), id + "/src/test/resources/features",
                        null),
                List.of(), List.of(), true);
    }

    @Test
    void everyStepIsMatchedTheWayCucumberMatchesIt() {
        Disk disk = new Disk(this.dir).file("core/src/test/java/com/shop/steps/CartSteps.java", STEPS)
            .file("core/src/test/resources/features/cart.feature", CART)
            .file("core/src/test/resources/features/broken.feature", "not gherkin")
            .file("web/src/test/resources/features/web.feature", "Feature: Web\n  Scenario: W\n    Given nothing\n");
        StepMatcher matcher = new StepMatcher(disk.root, new ProjectFeatures(disk.root));
        Map<String, Object> found = matcher.find(unit("core", SIGNATURES.ecosystem("maven").orElseThrow(), List.of()),
                List.of());
        assertThat(found).containsEntry("unit", "core").containsEntry("language", "java")
            .containsEntry("framework", "cucumber-jvm").containsEntry("definitions", 5).containsEntry("steps", 10);
        assertThat(found.get("missing")).isEqualTo(List.of(
                Map.of("feature", "core/src/test/resources/features/cart.feature", "scenario", "Lights", "step",
                        "the blue light shows"),
                Map.of("feature", "core/src/test/resources/features/cart.feature", "scenario", "Missing", "step",
                        "nothing is defined")));
        @SuppressWarnings("unchecked")
        List<String> unreadable = (List<String>) found.get("unreadable");
        assertThat(unreadable).hasSize(3);
        assertThat(unreadable.get(0)).startsWith("parameter type color in core/src/test/java/com/shop/steps/CartSteps.java: ");
        assertThat(unreadable.get(1)).startsWith("step definition \"a broken {unknown} step\": ");
        assertThat(unreadable.get(2)).startsWith("core/src/test/resources/features/broken.feature: not valid Gherkin");
        assertThat(found.get("nextStep")).asString().startsWith("Write a step definition in the glue package");
    }

    @Test
    void onlyTheNamedFeatureFilesAreCheckedAndACleanRunSaysSo() {
        Disk disk = new Disk(this.dir).file("core/src/test/java/Steps.java", "@Given(\"a step\") void a() {}")
            .file("core/src/test/resources/features/a.feature", "Feature: A\n  Scenario: A\n    Given a step\n")
            .file("core/src/test/resources/features/b.feature", "Feature: B\n  Scenario: B\n    Given another step\n")
            .file("core/src/test/resources/features/c.feature", "not gherkin");
        StepMatcher matcher = new StepMatcher(disk.root, new ProjectFeatures(disk.root));
        Unit core = unit("core", SIGNATURES.ecosystem("gradle").orElseThrow(), List.of("kotlin"));
        Map<String, Object> found = matcher.find(core, List.of("core/src/test/resources/features/a.feature"));
        assertThat(found).containsEntry("language", "kotlin").containsEntry("missing", List.of())
            .containsEntry("unreadable", List.of()).containsEntry("nextStep", "Every step has a step definition.");
        Map<String, Object> unreadable = matcher.find(core, List.of("core/src/test/resources/features/c.feature"));
        assertThat(unreadable).containsEntry("missing", List.of());
        assertThat(unreadable.get("unreadable")).asInstanceOf(InstanceOfAssertFactories.LIST).hasSize(1);
        assertThat(unreadable.get("nextStep")).asString().startsWith("Write a step definition");
        Map<String, Object> root = matcher.find(unit(".", SIGNATURES.ecosystem("maven").orElseThrow(), List.of()),
                List.of());
        assertThat(root).containsEntry("definitions", 0).containsEntry("steps", 2);
    }

    @Test
    void aUnitWithoutCucumberJvmIsRefused() {
        StepMatcher matcher = new StepMatcher(this.dir, new ProjectFeatures(this.dir));
        assertThatThrownBy(() -> matcher.find(unit("web", SIGNATURES.ecosystem("npm").orElseThrow(), List.of()),
                List.of())).isInstanceOf(SpecException.class)
            .hasMessage("Step definitions are matched for Cucumber JVM units; unit web is npm.");
    }

    @Test
    void aJavaStringLiteralsEscapesAreRead() {
        assertThat(StepMatcher.unescape("a\\tb\\\\c\\\"d\\n\\'e\\")).isEqualTo("a\tb\\c\"d\n'e\\");
    }
}
