package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class GradleBuildTest {

    private static final String CATALOG = """
            # the build's versions
            [versions]
            junit = "6.1.3"

            [libraries]
            junit-jupiter = { module = "org.junit.jupiter:junit-jupiter", version.ref = "junit" }
            cucumber_java = { group = "io.cucumber", name = "cucumber-java", version = "8.0.4" }
            assertj = "org.assertj:assertj-core:3.27.0"
            guava = "com.google.guava:guava"
            odd = { version = "1" }

            [bundles]
            cucumber = ["cucumber-java", "junit-jupiter"]

            [plugins]
            spring-boot = { id = "org.springframework.boot", version = "4.2.0" }
            """;

    @TempDir
    Path dir;

    @Test
    void theCatalogResolvesLibrariesAndBundlesByTheirNormalizedAlias() {
        GradleBuild.Catalog catalog = GradleBuild.catalog(CATALOG);
        assertThat(catalog.libraries()).containsOnlyKeys("junit.jupiter", "cucumber.java", "assertj", "guava", "odd");
        assertThat(catalog.libraries().get("junit.jupiter"))
            .isEqualTo(new Dependency("org.junit.jupiter:junit-jupiter", null, "6.1.3", null));
        assertThat(catalog.libraries().get("cucumber.java").version()).isEqualTo("8.0.4");
        assertThat(catalog.libraries().get("assertj").version()).isEqualTo("3.27.0");
        assertThat(catalog.libraries().get("guava").version()).isNull();
        assertThat(catalog.libraries().get("odd").coordinate()).isEqualTo(":");
        assertThat(catalog.bundles()).containsEntry("cucumber", List.of("cucumber.java", "junit.jupiter"));
        assertThat(GradleBuild.catalog("").libraries()).isEmpty();
    }

    @Test
    void dependenciesAreReadInEveryNotation() {
        String script = """
                plugins { id 'org.springframework.boot' version '4.2.0' }
                dependencies {
                    implementation 'org.springframework.boot:spring-boot-starter-web'
                    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
                    testImplementation(platform("io.cucumber:cucumber-bom:8.0.4"))
                    testImplementation group: 'junit', name: 'junit', version: '4.13.2'
                    testRuntimeOnly group: 'org.example', name: 'runner'
                    testImplementation(libs.assertj)
                    testImplementation libs.bundles.cucumber
                    testImplementation(libs.guava.get())
                    testImplementation(libs.missing)
                    testImplementation(libs.bundles.missing)
                }
                """;
        assertThat(GradleBuild.dependencies(script, GradleBuild.catalog(CATALOG))).extracting(Dependency::evidence)
            .containsExactly(
                    "org.springframework.boot:spring-boot-starter-web (implementation), version from the build's platform",
                    "org.junit.jupiter:junit-jupiter (testImplementation) 6.1.3",
                    "io.cucumber:cucumber-bom (testImplementation) 8.0.4",
                    "junit:junit (testImplementation) 4.13.2",
                    "org.example:runner (testRuntimeOnly), version from the build's platform",
                    "org.assertj:assertj-core (testImplementation) 3.27.0",
                    "io.cucumber:cucumber-java (testImplementation) 8.0.4",
                    "org.junit.jupiter:junit-jupiter (testImplementation) 6.1.3",
                    "com.google.guava:guava (testImplementation), version from the build's platform");
    }

    @Test
    void settingsIncludeProjectsAsDirectories() {
        assertThat(GradleBuild.includes("""
                rootProject.name = 'shop'
                include 'app', ':lib:core'
                include(":web")
                includeBuild("tools")
                """)).containsExactly("app", "lib/core", "web");
    }

    @Test
    void theRootReadsItsSettingsAndCatalogAndAModuleReadsTheRootScriptToo() {
        Disk disk = new Disk(this.dir).file("settings.gradle.kts", "include(\"app\")\n")
            .file("build.gradle.kts", "subprojects { dependencies { \"testImplementation\"(\"x:y\") } }\n"
                    + "dependencies { testImplementation(libs.assertj) }\n")
            .file("gradle/libs.versions.toml", CATALOG)
            .file("app/build.gradle", "dependencies { testImplementation 'junit:junit:4.13.2' }\ntest { useJUnitPlatform() }");
        Declared root = GradleBuild.declared(disk.tree(), ".", ".", "gradle/libs.versions.toml");
        assertThat(root.files()).containsExactly("build.gradle.kts", "gradle/libs.versions.toml", "settings.gradle.kts");
        assertThat(root.modules()).containsExactly("app");
        assertThat(root.aggregator()).isTrue();
        assertThat(root.buildText()).contains("[plugins]");
        assertThat(root.dependencies()).extracting(Dependency::coordinate).containsExactly("org.assertj:assertj-core");
        Declared app = GradleBuild.declared(disk.tree(), "app", ".", "gradle/libs.versions.toml");
        assertThat(app.files()).containsExactly("app/build.gradle", "gradle/libs.versions.toml", "build.gradle.kts");
        assertThat(app.modules()).isEmpty();
        assertThat(app.aggregator()).isFalse();
        assertThat(app.buildText()).contains("useJUnitPlatform").contains("subprojects");
        assertThat(app.dependencies()).extracting(Dependency::coordinate)
            .containsExactly("org.assertj:assertj-core", "junit:junit");
        assertThat(app.properties()).isEqualTo(Map.of());
    }

    @Test
    void aStandaloneBuildHasNoSettingsCatalogOrModules() {
        Disk disk = new Disk(this.dir).file("build.gradle", "dependencies { testImplementation 'junit:junit:4.13.2' }")
            .dir("src");
        assertThat(GradleBuild.script(disk.tree(), ".")).isEqualTo("build.gradle");
        assertThat(GradleBuild.settings(disk.tree(), ".")).isEqualTo("settings.gradle");
        Declared declared = GradleBuild.declared(disk.tree(), ".", ".", "gradle/libs.versions.toml");
        assertThat(declared.files()).containsExactly("build.gradle");
        assertThat(declared.modules()).isEmpty();
        assertThat(declared.aggregator()).isFalse();
        new Disk(this.dir).file("settings.gradle", "include 'lib'");
        assertThat(GradleBuild.declared(disk.tree(), ".", ".", "gradle/libs.versions.toml").aggregator()).isFalse();
    }
}
