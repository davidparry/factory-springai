package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;
import com.davidparry.factory.specmcp.project.Signatures.Framework;

import static org.assertj.core.api.Assertions.assertThat;

class SignaturesTest {

    private static final Signatures SIGNATURES = Signatures.load();

    @Test
    void everyEcosystemIsDefinedAndOnlyMavenAndGradleCanBeSetUpAndRun() {
        assertThat(SIGNATURES.ecosystems()).extracting(Ecosystem::id)
            .containsExactly("maven", "gradle", "npm", "python", "go", "cargo", "dotnet");
        assertThat(SIGNATURES.ecosystems()).filteredOn(Ecosystem::testable).extracting(Ecosystem::id)
            .containsExactly("maven", "gradle");
        assertThat(SIGNATURES.ecosystem("nope")).isEmpty();
        Ecosystem maven = SIGNATURES.ecosystem("maven").orElseThrow();
        assertThat(maven.markers()).containsExactly("pom.xml");
        assertThat(maven.wrapper()).isEqualTo("mvnw");
        assertThat(maven.requires()).containsExactly("javac");
        assertThat(maven.run().test().getFirst()).isEqualTo("{launcher}");
        assertThat(maven.run().reports()).containsExactly("target/surefire-reports/TEST-*.xml");
        assertThat(SIGNATURES.ecosystem("npm").orElseThrow().wrapper()).isNull();
    }

    @Test
    void eachEcosystemNamesAUnitAndABddFramework() {
        SIGNATURES.ecosystems().forEach(ecosystem -> {
            assertThat(ecosystem.frameworks()).extracting(Framework::kind).as(ecosystem.id()).contains("unit", "bdd");
            assertThat(ecosystem.layout().features()).as(ecosystem.id()).isNotBlank();
            assertThat(ecosystem.extensions()).as(ecosystem.id()).isNotEmpty();
            assertThat(ecosystem.manifest().format()).as(ecosystem.id())
                .isIn("maven-pom", "gradle", "package-json", "pattern");
            ecosystem.languageVersion().forEach(source -> assertThat(source.property() != null
                    || (source.file() != null && source.pattern() != null)).as(ecosystem.id()).isTrue());
        });
        Framework cucumber = SIGNATURES.ecosystem("maven").orElseThrow().frameworks().stream()
            .filter(framework -> framework.id().equals("cucumber-jvm")).findFirst().orElseThrow();
        assertThat(cucumber.runners().getFirst().sources()).containsExactly("@IncludeEngines(\"cucumber\")");
        assertThat(cucumber.steps()).isNotBlank();
    }

    @Test
    void everyOfferedRecipeExistsForItsEcosystemAndItsTemplatesToo() {
        SIGNATURES.ecosystems().forEach(ecosystem -> ecosystem.recipes().forEach(id -> {
            Recipe recipe = Recipe.load(id).orElseThrow();
            assertThat(recipe.id()).isEqualTo(id);
            assertThat(recipe.ecosystem()).isEqualTo(ecosystem.id());
            assertThat(recipe.closes()).isNotEmpty();
            recipe.files().forEach(file -> assertThat(Recipe.template(file.template())).isNotBlank());
        }));
        assertThat(Recipe.load("nope")).isEmpty();
        assertThat(Recipe.template("RunCucumberTest.java.tmpl")).contains("@Suite(failIfNoTests = false)")
            .contains("@IncludeEngines(\"cucumber\")").contains("GLUE_PROPERTY_NAME, value = \"{gluePackage}\"");
    }

    @Test
    void theVersionsComeFromTheFactorysOwnPins() throws IOException {
        String pom = Files.readString(Path.of("..", "pom.xml"));
        Matcher pin = Pattern.compile("<cucumber.version>([^<]+)</cucumber.version>").matcher(pom);
        assertThat(pin.find()).isTrue();
        Recipe cucumber = Recipe.load("maven-cucumber").orElseThrow();
        assertThat(cucumber.imports()).first().satisfies(bom -> {
            assertThat(bom.coordinate()).isEqualTo("io.cucumber:cucumber-bom");
            assertThat(bom.version()).isEqualTo(pin.group(1));
            assertThat(bom.group()).isEqualTo("io.cucumber");
            assertThat(bom.artifact()).isEqualTo("cucumber-bom");
        });
        List.of("maven-cucumber", "gradle-cucumber", "maven-junit-jupiter", "gradle-junit-jupiter")
            .forEach(id -> Recipe.load(id).orElseThrow().imports()
                .forEach(bom -> assertThat(bom.version()).as(id).matches("\\d+\\.\\d+\\.\\d+")));
    }

    @Test
    void whatTheDataLeavesOutReadsAsEmpty() {
        assertThat(Lists.of((List<String>) null)).isEmpty();
        assertThat(Lists.of((Map<String, String>) null)).isEmpty();
        Ecosystem bare = new Ecosystem("x", null, null, null, null, null, null, null, null, null, null, null, null,
                null);
        assertThat(bare.languages()).isEmpty();
        assertThat(bare.testable()).isFalse();
        Signatures.Run run = new Signatures.Run(List.of("{launcher}"), null, null, null, null, null);
        assertThat(run.verify()).isEmpty();
        assertThat(run.verifyReports()).isEmpty();
        assertThat(new Ecosystem("x", null, null, null, null, null, null, null, null, null, null, null, run, null)
            .testable()).isFalse();
        assertThat(new Ecosystem("x", null, null, null, null, null, null, null, null, null, null, null, run,
                List.of("r")).testable()).isTrue();
    }
}
