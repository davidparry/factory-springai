package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;
import com.davidparry.factory.specmcp.project.Signatures.Framework;
import com.davidparry.factory.specmcp.project.Signatures.Layout;
import com.davidparry.factory.specmcp.project.Signatures.Manifest;
import com.davidparry.factory.specmcp.project.Signatures.Run;
import com.davidparry.factory.specmcp.project.Signatures.Runner;
import com.davidparry.factory.specmcp.project.Signatures.VersionSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectInspectorTest {

    static final String BOOT_POM = """
            <project>
              <parent>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-starter-parent</artifactId>
                <version>4.2.0</version>
              </parent>
              <groupId>com.shop</groupId>
              <artifactId>shop</artifactId>
              <version>1.0.0</version>
              <properties><java.version>25</java.version></properties>
              <dependencies>
                <dependency>
                  <groupId>org.springframework.boot</groupId>
                  <artifactId>spring-boot-starter-web</artifactId>
                </dependency>
                <dependency>
                  <groupId>org.springframework.boot</groupId>
                  <artifactId>spring-boot-starter-test</artifactId>
                  <scope>test</scope>
                </dependency>
              </dependencies>
            </project>
            """;

    static final String APPLICATION = """
            package com.shop;

            @SpringBootApplication
            public class ShopApplication {
                public static void main(String[] args) {
                }
            }
            """;

    @TempDir
    Path dir;

    @TempDir
    Path host;

    RunSettings settings;

    @BeforeEach
    void host() {
        Disk tools = new Disk(this.host).executable("bin/mvn", "#!/bin/sh").executable("bin/gradle", "#!/bin/sh")
            .executable("jdk/bin/javac", "#!/bin/sh");
        this.settings = new RunSettings(true, Duration.ofSeconds(60), Map.of("PATH",
                tools.root.resolve("bin").toString(), "JAVA_HOME", tools.root.resolve("jdk").toString()));
    }

    private Inspection inspect(Disk disk) {
        return new ProjectInspector(disk.root, this.settings).inspect();
    }

    static Disk bootProject(Disk disk) {
        return disk.file("pom.xml", BOOT_POM).executable("mvnw", "#!/bin/sh")
            .file("src/main/java/com/shop/ShopApplication.java", APPLICATION)
            .file("src/main/java/com/shop/cart/Cart.java", "package com.shop.cart;\npublic class Cart {}")
            .file("src/test/java/com/shop/ShopApplicationTests.java", "package com.shop;\nclass ShopApplicationTests {}")
            .file(".git/HEAD", "ref: refs/heads/main\n");
    }

    @Test
    void aSpringBootMavenProjectWithoutCucumberHasOneGapAndTheRecipeThatClosesIt() {
        Inspection inspection = inspect(bootProject(new Disk(this.dir)));
        assertThat(inspection.repository()).isTrue();
        assertThat(inspection.branch()).isEqualTo("main");
        assertThat(inspection.fingerprint()).hasSize(16);
        Unit unit = inspection.unit(".");
        assertThat(unit.ecosystem().id()).isEqualTo("maven");
        assertThat(unit.build()).isEqualTo(new Unit.Build("pom.xml", ".", "mvnw",
                inspection.root() + "/mvnw", List.of()));
        assertThat(unit.build().runnable()).isTrue();
        assertThat(unit.code().languages()).containsExactly("java");
        assertThat(unit.code().languageVersion()).isEqualTo("25");
        assertThat(unit.code().basePackage()).isEqualTo("com.shop");
        assertThat(unit.code().entryPoints()).containsExactly("com.shop.ShopApplication");
        assertThat(unit.code().productionTypes()).containsExactly("com.shop.ShopApplication", "com.shop.cart.Cart");
        assertThat(unit.code().testTypes()).containsExactly("com.shop.ShopApplicationTests");
        assertThat(unit.frameworks()).extracting(Unit.Found::id).containsExactly("spring-boot", "spring-boot-managed",
                "junit-jupiter");
        assertThat(unit.has("junit-jupiter")).isTrue();
        assertThat(unit.has("cucumber-jvm")).isFalse();
        assertThat(unit.frameworks().get(2)).isEqualTo(new Unit.Found("junit-jupiter", "unit", true, List.of(
                "org.springframework.boot:spring-boot-starter-test (test), managed by "
                        + "org.springframework.boot:spring-boot-starter-parent 4.2.0")));
        assertThat(unit.paths()).isEqualTo(new Unit.Paths(List.of("src/main/java"), List.of("src/test/java"),
                List.of("src/test/resources"), "src/test/resources/features", null));
        assertThat(unit.gaps()).containsExactly(Unit.BDD_MISSING);
        assertThat(unit.recipes()).containsExactly("maven-cucumber");
        assertThat(unit.testable()).isTrue();
        assertThat(inspection.nextStep()).startsWith("Each unit with gaps lists the recipes");
        Map<String, Object> tree = inspection.tree();
        assertThat(tree).containsKeys("root", "fingerprint", "git", "units", "nextStep");
        @SuppressWarnings("unchecked")
        Map<String, Object> reported = ((List<Map<String, Object>>) tree.get("units")).getFirst();
        assertThat(reported).containsEntry("id", ".").containsEntry("ecosystem", "maven")
            .containsEntry("gaps", List.of(Unit.BDD_MISSING)).containsEntry("testable", true);
        assertThat(reported.get("frameworks").toString()).contains("platform=[{id=spring-boot");
        assertThatThrownBy(() -> inspection.unit("core")).isInstanceOf(SpecException.class)
            .hasMessage("No unit 'core' at this root. The units are [.]; call project_inspect to see them.");
        assertThat(inspection.find("core")).isEmpty();
    }

    @Test
    void aReactorsModulesAreItsUnitsAndAFixtureBelowItIsNot() {
        Disk disk = new Disk(this.dir).file("pom.xml", """
                <project><groupId>com.shop</groupId><artifactId>shop</artifactId><version>1.0.0</version>
                  <packaging>pom</packaging>
                  <properties><maven.compiler.release>21</maven.compiler.release></properties>
                  <modules><module>core</module><module>web/</module></modules>
                </project>
                """).file("core/pom.xml", """
                <project><parent><groupId>com.shop</groupId><artifactId>shop</artifactId><version>1.0.0</version></parent>
                  <artifactId>core</artifactId>
                  <dependencies>
                    <dependency><groupId>org.junit.jupiter</groupId><artifactId>junit-jupiter</artifactId><scope>test</scope></dependency>
                    <dependency><groupId>io.cucumber</groupId><artifactId>cucumber-java</artifactId><scope>test</scope></dependency>
                    <dependency><groupId>io.cucumber</groupId><artifactId>cucumber-junit-platform-engine</artifactId><scope>test</scope></dependency>
                  </dependencies>
                </project>
                """).file("core/src/test/java/com/shop/RunCucumberTest.java", """
                package com.shop;
                @Suite
                @IncludeEngines("cucumber")
                @SelectPackages("com.shop.features")
                @ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.shop.steps")
                class RunCucumberTest {}
                """).file("core/src/test/resources/fixture/pom.xml", "<project/>")
            .file("web/pom.xml", """
                <project><parent><groupId>com.shop</groupId><artifactId>shop</artifactId><version>1.0.0</version></parent>
                  <dependencies>
                    <dependency><groupId>junit</groupId><artifactId>junit</artifactId><scope>test</scope></dependency>
                    <dependency><groupId>io.cucumber</groupId><artifactId>cucumber-java</artifactId><scope>test</scope></dependency>
                    <dependency><groupId>io.cucumber</groupId><artifactId>cucumber-junit-platform-engine</artifactId><scope>test</scope></dependency>
                  </dependencies>
                </project>
                """).file("web/src/test/java/web/RunWebTest.java", """
                @IncludeEngines("cucumber")
                @SelectClasspathResource("features/web")
                class RunWebTest {}
                """).file("samples/demo/pom.xml", "<project/>").file(".git", "gitdir: ../.git/worktrees/shop\n");
        Inspection inspection = inspect(disk);
        assertThat(inspection.units()).extracting(Unit::id).containsExactly("core", "web");
        assertThat(inspection.repository()).isTrue();
        assertThat(inspection.branch()).isNull();
        Unit core = inspection.unit("core");
        assertThat(core.build().root()).isEqualTo(".");
        assertThat(core.build().launcher()).isEqualTo("mvn");
        assertThat(core.code().languageVersion()).isEqualTo("21");
        assertThat(core.paths().features()).isEqualTo("core/src/test/resources/com/shop/features");
        assertThat(core.paths().glue()).isEqualTo("com.shop.steps");
        assertThat(core.gaps()).isEmpty();
        assertThat(core.frameworks()).filteredOn(found -> found.id().equals("cucumber-jvm")).singleElement()
            .satisfies(cucumber -> assertThat(cucumber.evidence()).contains(
                    "source core/src/test/java/com/shop/RunCucumberTest.java: @IncludeEngines(\"cucumber\")"));
        Unit web = inspection.unit("web");
        assertThat(web.paths().features()).isEqualTo("web/src/test/resources/features/web");
        assertThat(web.frameworks()).extracting(Unit.Found::id).containsExactly("junit4", "cucumber-jvm");
        assertThat(inspection.nextStep()).startsWith("Unit tests and Cucumber are wired in every unit");
    }

    @Test
    void aGradleBuildIsReadThroughItsSettingsCatalogAndScripts() {
        Disk disk = new Disk(this.dir).file("settings.gradle.kts", "include(\"app\")\n")
            .file("build.gradle.kts", "plugins { java }\n").file("gradlew", "#!/bin/sh")
            .file("gradle/libs.versions.toml", """
                [versions]
                junit = "6.1.3"
                [libraries]
                junit-jupiter = { module = "org.junit.jupiter:junit-jupiter", version.ref = "junit" }
                """).file("app/build.gradle.kts", """
                java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }
                dependencies { testImplementation(libs.junit.jupiter) }
                tasks.named<Test>("test") { useJUnitPlatform() }
                """).file("app/src/main/java/com/shop/Cart.java", "package com.shop;\nclass Cart {}");
        Inspection inspection = inspect(disk);
        assertThat(inspection.units()).extracting(Unit::id).containsExactly("app");
        Unit app = inspection.unit("app");
        assertThat(app.build().root()).isEqualTo(".");
        assertThat(app.build().launcher()).isEqualTo("gradle");
        assertThat(app.build().missing()).containsExactly("gradlew is not executable");
        assertThat(app.code().languageVersion()).isEqualTo("21");
        assertThat(app.frameworks()).singleElement().satisfies(junit -> {
            assertThat(junit.wired()).isTrue();
            assertThat(junit.evidence()).containsExactly("org.junit.jupiter:junit-jupiter (testImplementation) 6.1.3",
                    "build app/build.gradle.kts: useJUnitPlatform");
        });
        assertThat(app.gaps()).containsExactly(Unit.BDD_MISSING);
        assertThat(app.recipes()).containsExactly("gradle-cucumber");
    }

    @Test
    void twoBuildsInOneDirectoryAreTwoUnitsAndAFrameworkTheBuildDoesNotRunIsAGap() {
        Disk disk = new Disk(this.dir).file("pom.xml", """
                <project><dependencies>
                  <dependency><groupId>io.cucumber</groupId><artifactId>cucumber-java</artifactId></dependency>
                  <dependency><groupId>io.cucumber</groupId><artifactId>cucumber-junit-platform-engine</artifactId></dependency>
                </dependencies></project>
                """).file("build.gradle", "dependencies { testImplementation 'org.junit.jupiter:junit-jupiter:6.1.3' }")
            .file(".java-version", "1.8\n");
        Inspection inspection = inspect(disk);
        assertThat(inspection.units()).extracting(Unit::id).containsExactly(".", ".@gradle");
        Unit maven = inspection.unit(".");
        assertThat(maven.gaps()).containsExactly(Unit.UNIT_MISSING, Unit.BDD_NOT_WIRED);
        assertThat(maven.recipes()).containsExactly("maven-junit-jupiter", "maven-cucumber");
        assertThat(maven.code().languageVersion()).isEqualTo("8");
        Unit gradle = inspection.unit(".@gradle");
        assertThat(gradle.gaps()).containsExactly(Unit.UNIT_NOT_WIRED, Unit.BDD_MISSING);
        assertThat(inspection.repository()).isFalse();
    }

    @Test
    void otherEcosystemsAreDetectedButNeverSetUpOrRun() {
        Disk disk = new Disk(this.dir)
            .file("web/package.json", "{\"devDependencies\": {\"jest\": \"^30.0.0\"}}").file("web/jest.config.js", "")
            .file("web/.nvmrc", "v22.11.0\n").file("web/src/app.ts", "export const a = 1;")
            .file("py/requirements.txt", "pytest\n").dir("py/features/steps")
            .file("go/go.mod", "module shop\n\ngo 1.23\n").file("go/cart_test.go", "package shop\nfunc TestCart(t *testing.T) {}")
            .file("rs/Cargo.toml", "[package]\nname = \"shop\"\n[dev-dependencies]\ncucumber = \"0.21\"\n")
            .file("rs/src/lib.rs", "#[cfg(test)]\nmod tests {}")
            .file("net/Shop.csproj", "<Project><PackageReference Include=\"xunit\" /></Project>");
        Inspection inspection = inspect(disk);
        assertThat(inspection.units()).extracting(Unit::id).containsExactly("go", "net", "py", "rs", "web");
        assertThat(inspection.units()).noneMatch(Unit::testable);
        assertThat(inspection.unit("web").code().languageVersion()).isEqualTo("22.11.0");
        assertThat(inspection.unit("web").frameworks()).extracting(Unit.Found::id).containsExactly("jest");
        assertThat(inspection.unit("web").build().missing()).containsExactly("this release runs no npm tests",
                "npm is not on the PATH", "node is not on the PATH or in JAVA_HOME");
        assertThat(inspection.unit("py").frameworks()).extracting(Unit.Found::id).containsExactly("pytest", "behave");
        assertThat(inspection.unit("go").frameworks()).extracting(Unit.Found::id).containsExactly("go-test");
        assertThat(inspection.unit("go").paths().tests()).containsExactly("go");
        assertThat(inspection.unit("rs").frameworks()).extracting(Unit.Found::id).containsExactly("cargo-test",
                "cucumber-rs");
        assertThat(inspection.unit("net").frameworks()).extracting(Unit.Found::id).containsExactly("xunit");
        assertThat(inspection.nextStep()).startsWith("No unit here is one the factory sets up tests for yet");
    }

    @Test
    void aNewMavenProjectOnAHostWithoutTheToolsCanBeSetUpButNotRun() {
        Disk disk = new Disk(this.dir).file("pom.xml", "<project><artifactId>empty</artifactId></project>");
        Inspection inspection = new ProjectInspector(disk.root, RunSettings.OFF).inspect();
        Unit unit = inspection.unit(".");
        assertThat(unit.build().missing()).containsExactly("test runs are off on this host", "mvn is not on the PATH",
                "javac is not on the PATH or in JAVA_HOME");
        assertThat(unit.build().launcher()).isNull();
        assertThat(unit.build().executable()).isNull();
        assertThat(unit.testable()).isTrue();
        assertThat(unit.code().languageVersion()).isNull();
        assertThat(unit.code().basePackage()).isNull();
        assertThat(unit.paths().production()).containsExactly("src/main/java");
        assertThat(unit.gaps()).containsExactly(Unit.UNIT_MISSING, Unit.BDD_MISSING);
    }

    @Test
    void anEmptyRootHasNothingToSetUp() {
        Inspection inspection = inspect(new Disk(this.dir).file("README.md", "# shop"));
        assertThat(inspection.units()).isEmpty();
        assertThat(inspection.nextStep()).startsWith("No build file was found");
    }

    @Test
    void whatTheSignaturesLeaveOutIsNeitherAGapNorARecipe() {
        Ecosystem toy = new Ecosystem("toy", List.of("toy"), Map.of(".toy", "toy"), List.of("toy.build"), null, "toy",
                List.of(), new Manifest("pattern", List.of("toy.build"), List.of("^dep (\\S+)"), null, null), null,
                List.of(new VersionSource("missing.version", null, null)),
                new Layout(List.of("src"), List.of("test"), List.of(), "features", List.of(), null),
                List.of(new Framework("toyunit", "unit", List.of("toyunit"), null, null, null,
                        List.of(new Runner(List.of("toyrunner"), null, null)), null, null, null, null, null)),
                new Run(List.of("{launcher}"), null, null, null, null, null), List.of("nope"));
        Disk disk = new Disk(this.dir).file("toy.build", "dep toyunit\n").file("src/main.toy", "main");
        Inspection inspection = new ProjectInspector(disk.root, new Signatures(List.of(toy)), this.settings,
                ProjectTree.Limits.DEFAULT).inspect();
        Unit unit = inspection.unit(".");
        assertThat(unit.gaps()).containsExactly(Unit.UNIT_NOT_WIRED);
        assertThat(unit.recipes()).isEmpty();
        assertThat(unit.testable()).isFalse();
        assertThat(unit.code().languageVersion()).isNull();
        assertThat(unit.build().missing()).containsExactly("toy is not on the PATH");
    }

    @Test
    void aContainerRunNeedsDockerRatherThanTheHostBuildTool() {
        Disk docker = new Disk(this.host).executable("bin/docker", "#!/bin/sh");
        RunSettings boxed = new RunSettings(true, Duration.ofSeconds(60),
                Map.of("PATH", docker.root.resolve("bin").toString()), RunSettings.DOCKER);
        Disk project = new Disk(this.dir).file("pom.xml", "<project><artifactId>shop</artifactId></project>")
            .file("src/main/java/com/shop/Cart.java", "package com.shop;\npublic class Cart {}\n");
        Unit unit = new ProjectInspector(project.root, boxed).inspect().unit(".");
        assertThat(unit.build().missing()).isEmpty();
        assertThat(unit.build().launcher()).isEqualTo("mvn");
        assertThat(unit.build().executable()).isEqualTo("mvn");
        assertThat(unit.build().runnable()).isTrue();

        RunSettings missing = new RunSettings(true, Duration.ofSeconds(60), Map.of("PATH", "/no/docker"),
                RunSettings.DOCKER);
        assertThat(new ProjectInspector(project.root, missing).inspect().unit(".").build().missing())
            .containsExactly("docker is not on the PATH");
    }
}
