package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestSetupTest {

    private static final String RUNNER = "src/test/java/com/shop/cucumber/RunCucumberTest.java";

    private static final String SPRING = "src/test/java/com/shop/cucumber/CucumberSpringConfiguration.java";

    private static final String PROPERTIES = "src/test/resources/junit-platform.properties";

    @TempDir
    Path dir;

    @Test
    void aSpringBootMavenUnitGetsCucumberWithSpringItsGapsCloseAndASecondApplyChangesNothing() {
        Disk disk = ProjectInspectorTest.bootProject(disk("boot"));
        TestSetup setup = new TestSetup(disk.root);
        String cucumber = version("maven-cucumber", 0);

        Map<String, Object> applied = setup.apply(unit(disk, "."), "maven-cucumber", null, null);

        assertThat(applied).containsEntry("unit", ".").containsEntry("recipe", "maven-cucumber")
            .containsEntry("options", Map.of("spring", true, "glue", "com.shop.cucumber"))
            .containsEntry("added", List.of("io.cucumber:cucumber-bom " + cucumber + " (import)",
                    "io.cucumber:cucumber-java (test)", "io.cucumber:cucumber-junit-platform-engine (test)",
                    "org.junit.platform:junit-platform-suite (test)", "io.cucumber:cucumber-spring (test)"))
            .containsEntry("changed", List.of("pom.xml", RUNNER, SPRING, PROPERTIES)).containsEntry("kept", List.of())
            .containsEntry("nextStep", "Call project_inspect to confirm the gaps [bdd-missing, bdd-not-wired] are "
                    + "closed, then run_tests to prove the build still compiles and its tests still pass.");
        assertThat(read(disk, RUNNER)).startsWith("package com.shop.cucumber;\n")
            .contains("Runs the Cucumber scenarios under src/test/resources/features with")
            .contains("@SelectPackages(\"features\")").contains("value = \"com.shop.cucumber\")");
        assertThat(read(disk, SPRING)).startsWith("package com.shop.cucumber;\n");
        assertThat(read(disk, PROPERTIES)).isEqualTo("cucumber.publish.quiet=true\n");
        assertThat(Xml.parse(read(disk, "pom.xml"))).isPresent();
        Unit after = unit(disk, ".");
        assertThat(after.gaps()).isEmpty();
        assertThat(after.paths().glue()).isEqualTo("com.shop.cucumber");

        assertThat(setup.apply(after, "maven-cucumber", null, null)).containsEntry("added", List.of())
            .containsEntry("changed", List.of()).containsEntry("kept", List.of(RUNNER, SPRING, PROPERTIES))
            .containsEntry("nextStep", "Nothing changed: unit . already has everything maven-cucumber adds.");
    }

    @Test
    void aPlainMavenUnitGetsTheJunitBomTooAndItsPropertiesGainOnlyTheMissingKey() {
        Disk disk = disk("plain").file("pom.xml", "<project>\n  <groupId>g</groupId>\n</project>\n")
            .file("src/main/java/com/shop/Cart.java", "package com.shop;\npublic class Cart {}\n")
            .file(PROPERTIES, "a=b\n");
        Map<String, Object> applied = new TestSetup(disk.root).apply(unit(disk, "."), "maven-cucumber", false,
                "com.shop.steps");

        assertThat(applied).containsEntry("options", Map.of("spring", false, "glue", "com.shop.steps"))
            .containsEntry("added", List.of("io.cucumber:cucumber-bom " + version("maven-cucumber", 0) + " (import)",
                    "org.junit:junit-bom " + version("maven-cucumber", 1) + " (import)",
                    "io.cucumber:cucumber-java (test)", "io.cucumber:cucumber-junit-platform-engine (test)",
                    "org.junit.platform:junit-platform-suite (test)"))
            .containsEntry("changed", List.of("pom.xml", "src/test/java/com/shop/steps/RunCucumberTest.java", PROPERTIES));
        assertThat(read(disk, PROPERTIES)).isEqualTo("a=b\ncucumber.publish.quiet=true\n");
    }

    @Test
    void aGradleSubprojectGetsPlatformsDependenciesTheJunitPlatformAndTheRunnerInItsOwnDirectory() {
        Disk disk = disk("gradle").file("settings.gradle.kts", "include(\"app\")\n")
            .file("build.gradle.kts", "plugins { java }\n")
            .file("app/build.gradle.kts", "plugins {\n    java\n}\n\ndependencies {\n"
                    + "    testImplementation(\"org.junit.jupiter:junit-jupiter:5.11.0\")\n}\n")
            .file("app/src/main/java/com/acme/App.java", "package com.acme;\npublic class App {}\n")
            .file("app/" + PROPERTIES, "# shared\njunit.jupiter.execution.parallel.enabled=true");
        TestSetup setup = new TestSetup(disk.root);

        Map<String, Object> applied = setup.apply(unit(disk, "app"), "gradle-cucumber", null, "com.acme.bdd");

        assertThat(applied).containsEntry("options", Map.of("spring", false, "glue", "com.acme.bdd"))
            .containsEntry("added", List.of("io.cucumber:cucumber-bom " + version("gradle-cucumber", 0) + " (platform)",
                    "org.junit:junit-bom " + version("gradle-cucumber", 1) + " (platform)",
                    "io.cucumber:cucumber-java (testImplementation)",
                    "io.cucumber:cucumber-junit-platform-engine (testImplementation)",
                    "org.junit.platform:junit-platform-suite (testImplementation)",
                    "org.junit.platform:junit-platform-launcher (testRuntimeOnly)", "useJUnitPlatform()"))
            .containsEntry("changed", List.of("app/build.gradle.kts", "app/src/test/java/com/acme/bdd/RunCucumberTest.java",
                    "app/" + PROPERTIES));
        assertThat(read(disk, "app/build.gradle.kts")).isEqualTo("plugins {\n    java\n}\n\ndependencies {\n"
                + "    testImplementation(\"org.junit.jupiter:junit-jupiter:5.11.0\")\n"
                + "    testImplementation(platform(\"io.cucumber:cucumber-bom:" + version("gradle-cucumber", 0) + "\"))\n"
                + "    testImplementation(platform(\"org.junit:junit-bom:" + version("gradle-cucumber", 1) + "\"))\n"
                + "    testImplementation(\"io.cucumber:cucumber-java\")\n"
                + "    testImplementation(\"io.cucumber:cucumber-junit-platform-engine\")\n"
                + "    testImplementation(\"org.junit.platform:junit-platform-suite\")\n"
                + "    testRuntimeOnly(\"org.junit.platform:junit-platform-launcher\")\n}\n\n"
                + "tasks.named<Test>(\"test\") {\n    useJUnitPlatform()\n}\n");
        assertThat(read(disk, "app/src/test/java/com/acme/bdd/RunCucumberTest.java"))
            .contains("Runs the Cucumber scenarios under src/test/resources/features with");
        assertThat(read(disk, "app/" + PROPERTIES))
            .isEqualTo("# shared\njunit.jupiter.execution.parallel.enabled=true\ncucumber.publish.quiet=true\n");
        assertThat(setup.apply(unit(disk, "app"), "gradle-cucumber", null, "com.acme.bdd")).containsEntry("added", List.of())
            .containsEntry("changed", List.of());
    }

    @Test
    void aSpringBootGradleUnitLeavesTheJunitBomToSpringBoot() {
        Disk disk = disk("boot-gradle").file("build.gradle.kts", """
                plugins {
                    java
                    id("org.springframework.boot") version "4.2.0"
                    id("io.spring.dependency-management") version "1.1.7"
                }

                dependencies {
                    implementation("org.springframework.boot:spring-boot-starter-web")
                }
                """).file("src/main/java/com/shop/App.java", "package com.shop;\npublic class App {}\n");

        assertThat(new TestSetup(disk.root).apply(unit(disk, "."), "gradle-junit-jupiter", null, null))
            .containsEntry("added", List.of("org.junit.jupiter:junit-jupiter (testImplementation)",
                    "org.junit.platform:junit-platform-launcher (testRuntimeOnly)", "useJUnitPlatform()"));
    }

    @Test
    void aRecipeWithoutTasksOrOptionsFillsEachPlaceholderFromTheUnitAndItsLayout() {
        Disk disk = disk("toy").file("settings.gradle.kts", "include(\"app\")\n")
            .file("build.gradle.kts", "plugins { java }\n").file("app/build.gradle", "plugins { id 'java' }\n")
            .file("app/src/main/java/com/acme/App.java", "package com.acme;\npublic class App {}\n")
            .file("app/" + PROPERTIES, "");
        Unit app = unit(disk, "app");
        Ecosystem gradle = app.ecosystem();
        Ecosystem toy = new Ecosystem(gradle.id(), gradle.languages(), gradle.extensions(), gradle.markers(),
                gradle.wrapper(), gradle.tool(), gradle.requires(), gradle.manifest(), gradle.modules(),
                gradle.languageVersion(), gradle.layout(), gradle.frameworks(), gradle.run(), List.of("toy-gradle"));
        Unit.Paths paths = new Unit.Paths(app.paths().production(), app.paths().tests(), app.paths().testResources(),
                "app/features", null);
        Unit unit = new Unit(app.id(), app.dir(), toy, app.build(), app.code(), app.frameworks(), paths, app.gaps(),
                List.of("toy-gradle"), true);

        Map<String, Object> applied = new TestSetup(disk.root).apply(unit, "toy-gradle", null, null);

        assertThat(applied).containsEntry("options", Map.of())
            .containsEntry("added", List.of("org.example:toy (testImplementation)"));
        assertThat(read(disk, "app/build.gradle"))
            .isEqualTo("plugins { id 'java' }\n\ndependencies {\n    testImplementation 'org.example:toy'\n}\n");
        assertThat(read(disk, "app/src/test/java/placeholders.txt")).isEqualTo("""
                testRoot=app/src/test/java
                testResources=app/src/test/resources
                gluePackage=
                gluePath=
                featuresPackage=features
                featuresPath=features
                """);
        assertThat(read(disk, "app/" + PROPERTIES)).isEqualTo("cucumber.publish.quiet=true\n");
    }

    @Test
    void aRecipeIsAppliedOnlyWhereItFitsTheUnitItsBuildFileAndItsOptions() {
        Disk plain = disk("refused").file("pom.xml", "<project>\n  <groupId>g</groupId>\n</project>\n");
        TestSetup setup = new TestSetup(plain.root);
        Unit unit = unit(plain, ".");
        assertThatThrownBy(() -> setup.apply(unit, "gradle-cucumber", null, null))
            .hasMessage("No recipe 'gradle-cucumber' for unit .: its maven build takes [maven-junit-jupiter, "
                    + "maven-cucumber]. Call project_inspect to see which recipes close its gaps.");
        assertThatThrownBy(() -> setup.apply(unit, "maven-nope", null, null)).hasMessageStartingWith("No recipe 'maven-nope'");
        assertThatThrownBy(() -> setup.apply(unit, "maven-cucumber", true, null)).hasMessage("The spring option is for "
                + "a Spring Boot unit, and unit . declares no Spring Boot dependency.");
        assertThatThrownBy(() -> setup.apply(unit, "maven-cucumber", false, null)).hasMessage("Unit . has no base "
                + "package yet, so options.glue must name the package its step definitions go in.");
        assertThatThrownBy(() -> setup.apply(unit, "maven-cucumber", false, "com..shop"))
            .hasMessage("options.glue \"com..shop\" is not a Java package name.");

        Disk kotlin = disk("kotlin").file("pom.xml", "<project/>")
            .file("src/main/kotlin/com/shop/Cart.kt", "package com.shop\nclass Cart\n");
        assertThatThrownBy(() -> new TestSetup(kotlin.root).apply(unit(kotlin, "."), "maven-junit-jupiter", null, null))
            .hasMessage("Unit . is not one the factory sets up tests for: its code is in [kotlin], and the recipes "
                    + "write Java.");
        Disk broken = disk("broken").file("pom.xml", "<project>");
        assertThatThrownBy(() -> new TestSetup(broken.root).apply(unit(broken, "."), "maven-junit-jupiter", null, null))
            .hasMessage("pom.xml is not a well-formed Maven POM; fix it before setting up tests.");
        Disk settings = disk("settings").file("pom.xml", "<settings/>");
        assertThatThrownBy(() -> new TestSetup(settings.root).apply(unit(settings, "."), "maven-junit-jupiter", null,
                null)).hasMessage("pom.xml is not a well-formed Maven POM; fix it before setting up tests.");
        Disk scriptless = disk("scriptless").file("settings.gradle", "rootProject.name = 'solo'\n")
            .file("src/main/java/com/solo/App.java", "package com.solo;\npublic class App {}\n");
        assertThatThrownBy(() -> new TestSetup(scriptless.root).apply(unit(scriptless, "."), "gradle-junit-jupiter",
                null, null)).hasMessage("Unit . has no build script at build.gradle to add the test dependencies to.");
    }

    private Disk disk(String name) {
        try {
            return new Disk(Files.createDirectories(this.dir.resolve(name)));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static Unit unit(Disk disk, String id) {
        return new ProjectInspector(disk.root, RunSettings.OFF).inspect().unit(id);
    }

    private static String version(String recipe, int imported) {
        return Recipe.load(recipe).orElseThrow().imports().get(imported).version();
    }

    private static String read(Disk disk, String path) {
        try {
            return Files.readString(disk.root.resolve(path));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
