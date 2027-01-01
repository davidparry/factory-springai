package com.davidparry.factory.specmcp.project.runner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.project.ProjectInspector;
import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.project.Signatures;
import com.davidparry.factory.specmcp.project.Unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestRunnerSandboxTest {

    private static final Instant NOW = Instant.parse("2026-12-17T10:15:30Z");

    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @TempDir
    Path dir;

    @TempDir
    Path host;

    Path root;

    RunSettings settings;

    final List<List<String>> started = new ArrayList<>();

    @BeforeEach
    void project() throws IOException {
        this.root = this.dir.toRealPath();
        write("pom.xml", "<project><groupId>com.shop</groupId><artifactId>shop</artifactId><version>1</version></project>");
        write("src/main/java/com/shop/Cart.java", "package com.shop;\npublic class Cart {}\n");
        executable(this.root.resolve("mvnw"), "#!/bin/sh\n");
        Path docker = this.host.toRealPath().resolve("bin/docker");
        executable(docker, "#!/bin/sh\n");
        this.settings = new RunSettings(true, Duration.ofSeconds(30),
                Map.of("PATH", docker.getParent().toString()), RunSettings.DOCKER);
    }

    @Test
    void aCachedCheckoutRunsOfflineWithoutAFetch() throws IOException {
        stamp();
        report();
        Map<String, Object> run = runner(new TestRunnerTest.FakeProcess("BUILD SUCCESS\n", 0, true),
                new TestRunnerTest.FakeProcess("", 0, true)).run(unit());

        assertThat(this.started).hasSize(1);
        assertThat(this.started.getFirst()).contains("--network", "none", Sandbox.MAVEN_IMAGE);
        assertThat(this.started.getFirst().getLast()).contains("./mvnw -o ").doesNotContain("skipTests");
        assertThat(run).containsEntry("status", "passed").containsEntry("command",
                "mvnw -B -fae -Dmaven.test.failure.ignore=true clean test");
    }

    @Test
    void anUncachedCheckoutFetchesWithTheNetworkThenRunsOffline() throws IOException {
        report();
        TestRunnerTest.FakeProcess fetch = new TestRunnerTest.FakeProcess("fetched\n", 0, true);
        Map<String, Object> run = runner(fetch, new TestRunnerTest.FakeProcess("BUILD SUCCESS\n", 0, true)).run(unit());

        assertThat(this.started).hasSize(2);
        assertThat(this.started.get(0)).contains("--network", "bridge");
        assertThat(this.started.get(0).getLast()).contains("maven.repo.local").contains(".spec/deps/stamp")
            .contains("-Dmaven.test.failure.ignore=true").contains("clean verify");
        assertThat(this.started.get(1)).contains("--network", "none").last().asString().contains("clean test");
        assertThat(run).containsEntry("status", "passed");
    }

    @Test
    void aTestOnlyDefinitionFetchesTheTestCommand() throws IOException {
        report();
        Unit source = unit();
        Signatures.Ecosystem ecosystem = source.ecosystem();
        Signatures.Run definition = ecosystem.run();
        Signatures.Ecosystem testOnly = new Signatures.Ecosystem(ecosystem.id(), ecosystem.languages(),
                ecosystem.extensions(), ecosystem.markers(), ecosystem.wrapper(), ecosystem.tool(),
                ecosystem.requires(), ecosystem.manifest(), ecosystem.modules(), ecosystem.languageVersion(),
                ecosystem.layout(), ecosystem.frameworks(), new Signatures.Run(definition.test(), null,
                        definition.module(), definition.reports(), null, definition.compileFailures()),
                ecosystem.recipes());
        Unit unit = new Unit(source.id(), source.dir(), testOnly, source.build(), source.code(), source.frameworks(),
                source.paths(), source.gaps(), source.recipes(), true);
        Map<String, Object> run = runner(new TestRunnerTest.FakeProcess("fetched\n", 0, true),
                new TestRunnerTest.FakeProcess("BUILD SUCCESS\n", 0, true)).run(unit);

        assertThat(this.started.getFirst().getLast()).contains("clean test").doesNotContain("verify")
            .doesNotContain("clean verify");
        assertThat(run).containsEntry("status", "passed");
    }

    @Test
    void aFetchThatBreaksOrTimesOutIsLoggedAndTheTestsDoNotRun() {
        Map<String, Object> broken = runner(new TestRunnerTest.FakeProcess("Could not resolve\n", 1, true),
                new TestRunnerTest.FakeProcess("", 0, true)).run(unit());
        assertThat(broken).containsEntry("status", "broken").containsEntry("output", "Could not resolve\n")
            .containsEntry("tests", 0);
        assertThat(this.started).hasSize(1);

        this.started.clear();
        TestRunnerTest.FakeProcess hung = new TestRunnerTest.FakeProcess("still fetching\n", 0, false);
        Map<String, Object> timeout = runner(hung, new TestRunnerTest.FakeProcess("", 0, true)).run(unit());
        assertThat(timeout).containsEntry("status", "timeout").containsEntry("exitCode", null);
        assertThat(hung.destroyed).isTrue();
        assertThat(this.started.getLast()).contains("kill");
    }

    @Test
    void aFetchThatDoesNotStartIsRefusedAndAnInterruptedFetchStopsTheContainer() {
        Processes missing = (command, directory, environment) -> {
            throw new IOException("docker missing");
        };
        assertThatThrownBy(() -> new TestRunner(this.root, this.settings, missing, CLOCK).run(unit()))
            .isInstanceOf(SpecException.class)
            .hasMessage("The tests of unit . did not start: docker missing");

        TestRunnerTest.FakeProcess fetch = new TestRunnerTest.FakeProcess("", 0, true);
        fetch.interrupts = true;
        assertThatThrownBy(() -> runner(fetch, new TestRunnerTest.FakeProcess("", 0, true)).run(unit()))
            .hasMessage("The test run of unit . was interrupted and stopped.");
        assertThat(Thread.interrupted()).isTrue();
        assertThat(fetch.destroyed).isTrue();
    }

    @Test
    void aTimedOutOrInterruptedContainerRunIsKilledByName() throws IOException {
        stamp();
        TestRunnerTest.FakeProcess hung = new TestRunnerTest.FakeProcess("Running\n", 0, false);
        Map<String, Object> run = runner(new TestRunnerTest.FakeProcess("", 0, true), hung).run(unit());
        assertThat(run).containsEntry("status", "timeout");
        assertThat(hung.destroyed).isTrue();
        assertThat(this.started.getLast().subList(0, 2)).containsExactly(
                this.host.toRealPath().resolve("bin/docker").toString(), "kill");

        this.started.clear();
        TestRunnerTest.FakeProcess interrupted = new TestRunnerTest.FakeProcess("", 0, true);
        interrupted.interrupts = true;
        assertThatThrownBy(() -> runner(new TestRunnerTest.FakeProcess("", 0, true), interrupted).run(unit()))
            .hasMessage("The test run of unit . was interrupted and stopped.");
        assertThat(Thread.interrupted()).isTrue();
        assertThat(interrupted.destroyed).isTrue();
    }

    @Test
    void aKillThatCannotStartStillStopsTheDockerClient() throws IOException {
        stamp();
        TestRunnerTest.FakeProcess hung = new TestRunnerTest.FakeProcess("Running\n", 0, false);
        TestRunner runner = new TestRunner(this.root, this.settings, (command, directory, environment) -> {
            this.started.add(List.copyOf(command));
            if (command.contains("kill")) {
                throw new IOException("gone");
            }
            return hung;
        }, CLOCK);

        assertThat(runner.run(unit())).containsEntry("status", "timeout");
        assertThat(hung.destroyed).isTrue();
    }

    @Test
    void aKillThatIsInterruptedStillStopsTheDockerClient() throws IOException {
        stamp();
        TestRunnerTest.FakeProcess hung = new TestRunnerTest.FakeProcess("Running\n", 0, false);
        TestRunnerTest.FakeProcess killer = new TestRunnerTest.FakeProcess("", 0, true);
        killer.interrupts = true;
        TestRunner runner = new TestRunner(this.root, this.settings, (command, directory, environment) -> {
            this.started.add(List.copyOf(command));
            return command.contains("kill") ? killer : hung;
        }, CLOCK);

        assertThat(runner.run(unit())).containsEntry("status", "timeout");
        assertThat(Thread.interrupted()).isTrue();
        assertThat(hung.destroyed).isTrue();
    }

    @Test
    void dockerMissingFromThePathStillTriesTheDockerCommand() throws IOException {
        stamp();
        RunSettings bare = new RunSettings(true, Duration.ofSeconds(30), Map.of("PATH", "/no/docker"),
                RunSettings.DOCKER);
        Unit unit = new Unit(unit().id(), unit().dir(), unit().ecosystem(),
                new Unit.Build("pom.xml", ".", "mvnw", this.root.resolve("mvnw").toString(), List.of()), unit().code(),
                unit().frameworks(), unit().paths(), unit().gaps(), unit().recipes(), true);
        report();
        Map<String, Object> run = new TestRunner(this.root, bare, (command, directory, environment) -> {
            this.started.add(List.copyOf(command));
            Path reports = this.root.resolve("target/surefire-reports/TEST-com.shop.CartTest.xml");
            Files.createDirectories(reports.getParent());
            Files.writeString(reports, "<testsuite><testcase classname=\"com.shop.CartTest\" name=\"adds\"/></testsuite>");
            Files.setLastModifiedTime(reports, FileTime.from(NOW));
            return new TestRunnerTest.FakeProcess("BUILD SUCCESS\n", 0, true);
        }, CLOCK).run(unit);
        assertThat(this.started.getFirst().getFirst()).isEqualTo("docker");
        assertThat(run).containsEntry("status", "passed");
    }

    private TestRunner runner(Process fetch, Process run) {
        return new TestRunner(this.root, this.settings, (command, directory, environment) -> {
            this.started.add(List.copyOf(command));
            if (command.contains("kill")) {
                return new TestRunnerTest.FakeProcess("", 0, true);
            }
            boolean fetching = command.contains("--network") && command.contains("bridge");
            if (!fetching) {
                Path reports = this.root.resolve("target/surefire-reports/TEST-com.shop.CartTest.xml");
                Files.createDirectories(reports.getParent());
                Files.writeString(reports,
                        "<testsuite><testcase classname=\"com.shop.CartTest\" name=\"adds\"/></testsuite>");
                Files.setLastModifiedTime(reports, FileTime.from(NOW));
            }
            return fetching ? fetch : run;
        }, CLOCK);
    }

    private Unit unit() {
        return new ProjectInspector(this.root, this.settings).inspect().unit(".");
    }

    private void stamp() throws IOException {
        Files.createDirectories(this.root.resolve(".spec/deps"));
        Files.writeString(this.root.resolve(Sandbox.STAMP), Sandbox.stamp(this.root));
    }

    private void report() {
        // The fake docker writes the report when the offline run starts.
    }

    private void write(String path, String content) throws IOException {
        Path file = this.root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private static void executable(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rwxr-xr-x"));
    }
}
