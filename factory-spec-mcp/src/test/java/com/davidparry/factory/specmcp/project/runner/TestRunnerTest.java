package com.davidparry.factory.specmcp.project.runner;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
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
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.TddLog;
import com.davidparry.factory.specmcp.project.ProjectInspector;
import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.project.Signatures;
import com.davidparry.factory.specmcp.project.Unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestRunnerTest {

    private static final Instant NOW = Instant.parse("2026-12-17T10:15:30Z");

    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private static final String MAVEN = "mvnw -B -fae -Dmaven.test.failure.ignore=true test";

    @TempDir
    Path dir;

    @TempDir
    Path host;

    Path root;

    RunSettings settings;

    final List<Object> started = new ArrayList<>();

    final List<Write> writes = new ArrayList<>();

    @BeforeEach
    void project() throws IOException {
        this.root = this.dir.toRealPath();
        write("pom.xml", "<project><groupId>com.shop</groupId><artifactId>shop</artifactId><version>1</version></project>");
        write("src/main/java/com/shop/Cart.java", "package com.shop;\npublic class Cart {}\n");
        executable(this.root.resolve("mvnw"), "#!/bin/sh\n");
        Path jdk = this.host.toRealPath().resolve("jdk");
        executable(jdk.resolve("bin/javac"), "#!/bin/sh\n");
        this.settings = new RunSettings(true, Duration.ofSeconds(30), Map.of("JAVA_HOME", jdk.toString(), "PATH",
                "/usr/bin:/bin"));
    }

    @Test
    void aFailingRunIsRedWithEachOutcomeAndRunsTheDefinitionsCommandInTheBuildRoot() throws IOException {
        report("TEST-com.shop.CartTest.xml", "<testsuite><testcase classname=\"com.shop.CartTest\" name=\"adds\"/>"
                + "<testcase classname=\"com.shop.CartTest\" name=\"pays\"><failure message=\"not implemented: "
                + "Cart.pay\"/></testcase></testsuite>", NOW);
        FakeProcess process = new FakeProcess("Tests run: 2, Failures: 1\nBUILD SUCCESS\n", 0, true);
        process.inputFails = true;

        Map<String, Object> run = runner(process).run(unit());

        assertThat(this.started).containsExactly(List.of(this.root + "/mvnw", "-B", "-fae",
                "-Dmaven.test.failure.ignore=true", "test"), this.root, this.settings.environment());
        assertThat(run).containsEntry("unit", ".").containsEntry("status", "failed").containsEntry("runner", "mvnw")
            .containsEntry("command", MAVEN).containsEntry("compiled", true).containsEntry("exitCode", 0)
            .containsEntry("tests", 2).containsEntry("failures", 1).containsEntry("errors", 0).containsEntry("skipped", 0)
            .containsEntry("outcomes", List.of(Map.of("test", "com.shop.CartTest > pays", "outcome", "failed",
                    "message", "not implemented: Cart.pay"), Map.of("test", "com.shop.CartTest > adds", "outcome",
                            "passed")))
            .containsEntry("phase", "RED").doesNotContainKey("output")
            .containsEntry("nextStep", "Tests failed: the bar is RED. Each failure should be the missing production "
                    + "code - a stub's UnsupportedOperationException or a failed assertion - never a mistake in the test.");
        assertThat(Files.readString(this.root.resolve(".spec/state.json")))
            .contains("com.shop.CartTest > pays: not implemented: Cart.pay").contains("2026-12-17T10:15:30Z");
        assertThat(process.destroyed).isFalse();
    }

    @Test
    void aPassingRunIsGreenAndAReportOlderThanTheRunIsNotRead() throws IOException {
        report("TEST-a.xml", "<testsuite><testcase classname=\"A\" name=\"works\"/></testsuite>", NOW);
        report("TEST-old.xml", "<testsuite><testcase classname=\"Old\" name=\"broke\"><failure message=\"old\"/>"
                + "</testcase></testsuite>", NOW.minus(Duration.ofHours(1)));

        Map<String, Object> run = runner(new FakeProcess("BUILD SUCCESS\n", 0, true)).run(unit());

        assertThat(run).containsEntry("status", "passed").containsEntry("tests", 1).containsEntry("phase", "GREEN")
            .containsEntry("nextStep", "Every test passed: the bar is GREEN.");
    }

    @Test
    void aReportAnEarlierRunLeftIsNotReadUnlessThisRunWritesItAgain() throws IOException {
        left("TEST-com.shop.GoneTest.xml", "<testsuite><testcase classname=\"com.shop.GoneTest\" name=\"goes\">"
                + "<failure message=\"not implemented: Gone.go\"/></testcase></testsuite>", NOW.minusSeconds(1));
        left("TEST-com.shop.CartTest.xml", "<testsuite><testcase classname=\"com.shop.CartTest\" name=\"old\"/>"
                + "</testsuite>", NOW.minus(Duration.ofHours(1)));
        report("TEST-com.shop.CartTest.xml", "<testsuite><testcase classname=\"com.shop.CartTest\" name=\"adds\"/>"
                + "</testsuite>", NOW);
        this.writes.add(() -> {
            Path folder = Files.createDirectories(this.root.resolve("target/surefire-reports/TEST-folder.xml"));
            Files.setLastModifiedTime(folder, FileTime.from(NOW));
        });

        Map<String, Object> run = runner(new FakeProcess("BUILD SUCCESS\n", 0, true)).run(unit());

        assertThat(run).containsEntry("status", "passed").containsEntry("tests", 1)
            .containsEntry("outcomes", List.of(Map.of("test", "com.shop.CartTest > adds", "outcome", "passed")));
    }

    @Test
    void aBuildThatDidNotCompileOrFailedOutsideItsTestsIsBrokenWithTheEndOfItsOutput() {
        Map<String, Object> compile = runner(new FakeProcess("[ERROR] COMPILATION ERROR :\n[ERROR] cannot find symbol\n",
                1, true)).run(unit());
        assertThat(compile).containsEntry("status", "broken").containsEntry("compiled", false)
            .containsEntry("exitCode", 1).containsEntry("phase", "RED")
            .containsEntry("output", "[ERROR] COMPILATION ERROR :\n[ERROR] cannot find symbol\n")
            .containsEntry("nextStep", "The build broke before its tests finished: read output, fix the test sources or "
                    + "the setup, and run the tests again.");

        Map<String, Object> goal = runner(new FakeProcess("[ERROR] Failed to execute goal\n", 1, true)).run(unit());
        assertThat(goal).containsEntry("status", "broken").containsEntry("compiled", true)
            .containsEntry("output", "[ERROR] Failed to execute goal\n");
    }

    @Test
    void aRunWithoutTestsKeepsThePhase() {
        Map<String, Object> run = runner(new FakeProcess("BUILD SUCCESS\n", 0, true)).run(unit());

        assertThat(run).containsEntry("status", "no-tests").containsEntry("tests", 0).containsEntry("phase", "START")
            .containsEntry("nextStep", "The build ran no test: call project_inspect to see whether the test runner is "
                    + "wired.");
    }

    @Test
    void aRunPastItsTimeoutIsStoppedAndItsReportsAreNotRead() throws IOException {
        report("TEST-a.xml", "<testsuite><testcase classname=\"A\" name=\"works\"/></testsuite>", NOW);
        FakeProcess process = new FakeProcess("Running com.shop.CartTest\n", 0, false);

        Map<String, Object> run = runner(process).run(unit());

        assertThat(run).containsEntry("status", "timeout").containsEntry("exitCode", null).containsEntry("tests", 0)
            .containsEntry("phase", "START").containsEntry("output", "Running com.shop.CartTest\n")
            .containsEntry("nextStep", "The run passed the 30-second limit and was stopped with every process it "
                    + "started.");
        assertThat(process.destroyed).isTrue();
    }

    @Test
    void anInterruptedRunIsStoppedAndAProcessThatDoesNotStartIsRefused() {
        FakeProcess process = new FakeProcess("", 0, true);
        process.interrupts = true;
        assertThatThrownBy(() -> runner(process).run(unit())).isInstanceOf(SpecException.class)
            .hasMessage("The test run of unit . was interrupted and stopped.");
        assertThat(Thread.interrupted()).isTrue();
        assertThat(process.destroyed).isTrue();

        Processes missing = (command, directory, environment) -> {
            throw new IOException("No such file or directory");
        };
        assertThatThrownBy(() -> new TestRunner(this.root, this.settings, missing, CLOCK).run(unit()))
            .hasMessage("The tests of unit . did not start: No such file or directory");
        assertThat(Files.exists(this.root.resolve(".spec/state.json"))).isFalse();
    }

    @Test
    void aHostThatCannotRunTheTestsRunsNothingAndAnUntestableUnitIsRefused() {
        RunSettings off = new RunSettings(false, Duration.ofSeconds(30), this.settings.environment());
        Unit unit = new ProjectInspector(this.root, off).inspect().unit(".");

        assertThat(new TestRunner(this.root, off, (command, directory, environment) -> {
            throw new AssertionError("nothing may start");
        }, CLOCK).run(unit)).isEqualTo(Map.of("unit", ".", "status", "unavailable", "missing",
                List.of("test runs are off on this host"), "nextStep", "This host cannot run the tests (test runs are "
                        + "off on this host): a person runs them and confirms the result."));
        assertThat(Files.exists(this.root.resolve(".spec/state.json"))).isFalse();
        Unit untestable = new Unit(unit.id(), unit.dir(), unit.ecosystem(), unit.build(), unit.code(), unit.frameworks(),
                unit.paths(), unit.gaps(), unit.recipes(), false);
        assertThatThrownBy(() -> runner(new FakeProcess("", 0, true)).run(untestable))
            .hasMessage("Unit . is not one the factory runs tests for.");
    }

    @Test
    void aUnitBelowTheBuildRootIsPickedWithTheModuleArguments() {
        Unit root = unit();
        Signatures signatures = Signatures.load();
        Unit maven = new Unit("app", "app", root.ecosystem(), new Unit.Build("app/pom.xml", ".", "mvn", "/opt/mvn",
                List.of()), root.code(), root.frameworks(), root.paths(), root.gaps(), root.recipes(), true);
        Unit gradle = new Unit("lib", "services/lib", signatures.ecosystem("gradle").orElseThrow(), new Unit.Build(
                "services/lib/build.gradle", "services", "gradlew", "/opt/gradlew", List.of()), root.code(),
                root.frameworks(), root.paths(), root.gaps(), root.recipes(), true);

        assertThat(TestRunner.command(maven, maven.ecosystem().run(), "mvn")).containsExactly("mvn", "-B", "-fae",
                "-Dmaven.test.failure.ignore=true", "-pl", "app", "-am", "test");
        assertThat(TestRunner.command(gradle, gradle.ecosystem().run(), "gradlew")).containsExactly("gradlew", "-p", "lib",
                "cleanTest", "test", "--continue", "--console=plain", "--no-daemon");
    }

    @Test
    void theSystemStartsACommandWithOnlyTheEnvironmentGivenAndInputOfItsOwn() throws Exception {
        Path script = this.root.resolve("show.sh");
        executable(script, "#!/bin/sh\n/usr/bin/env\n/bin/cat\necho \"args: $*\"\n");

        Process process = Processes.system().start(List.of(script.toString(), "one", "two"), this.root,
                Map.of("ONLY", "this"));
        process.getOutputStream().close();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(process.waitFor()).isZero();
        assertThat(output).contains("ONLY=this").contains("args: one two").doesNotContain("HOME=");
    }

    @Test
    void aRealRunWritesItsReportsInTheBuildRootAndTheirOutcomeIsLogged() throws IOException {
        executable(this.root.resolve("mvnw"), """
                #!/bin/sh
                /bin/mkdir -p target/surefire-reports
                echo '<testsuite><testcase classname="com.shop.CartTest" name="adds"><failure message="not implemented: Cart.add"/></testcase></testsuite>' > target/surefire-reports/TEST-com.shop.CartTest.xml
                echo "Tests run: 1, Failures: 1"
                """);

        Map<String, Object> run = new TestRunner(this.root, this.settings, Processes.system(), Clock.systemUTC())
            .run(unit());

        assertThat(run).containsEntry("status", "failed").containsEntry("exitCode", 0).containsEntry("tests", 1)
            .containsEntry("phase", "RED");
        assertThat(TddLog.report(this.root)).containsEntry("phase", "RED");
    }

    @Test
    void aRealRunPastItsTimeoutIsStoppedWithEveryProcessItStarted() throws IOException {
        executable(this.root.resolve("mvnw"), "#!/bin/sh\necho started\n/bin/sleep 30\n");
        RunSettings quick = new RunSettings(true, Duration.ofSeconds(1), this.settings.environment());
        Unit unit = new ProjectInspector(this.root, quick).inspect().unit(".");
        long start = System.nanoTime();

        Map<String, Object> run = new TestRunner(this.root, quick, Processes.system(), Clock.systemUTC()).run(unit);

        assertThat(run).containsEntry("status", "timeout").containsEntry("exitCode", null)
            .containsEntry("output", "started\n");
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(9));
    }

    /** A runner whose build starts as {@code process}, writing the reports the test gave on its way. */
    private TestRunner runner(Process process) {
        return new TestRunner(this.root, this.settings, (command, directory, environment) -> {
            this.started.addAll(List.of(command, directory, environment));
            for (Write write : this.writes) {
                write.run();
            }
            return process;
        }, CLOCK);
    }

    private Unit unit() {
        return new ProjectInspector(this.root, this.settings).inspect().unit(".");
    }

    /** A report the run's build writes when it starts, last modified at {@code modified}. */
    private void report(String name, String xml, Instant modified) {
        this.writes.add(() -> left(name, xml, modified));
    }

    /** A report an earlier run left, there before this run starts. */
    private void left(String name, String xml, Instant modified) throws IOException {
        Path file = this.root.resolve("target/surefire-reports/" + name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, xml);
        Files.setLastModifiedTime(file, FileTime.from(modified));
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

    /** A file the build writes. */
    @FunctionalInterface
    interface Write {

        void run() throws IOException;
    }

    /** A process that has already written its output and exits as told. */
    static final class FakeProcess extends Process {

        private final String output;

        private final int exit;

        private final boolean finishes;

        boolean interrupts;

        boolean inputFails;

        boolean destroyed;

        FakeProcess(String output, int exit, boolean finishes) {
            this.output = output;
            this.exit = exit;
            this.finishes = finishes;
        }

        @Override
        public OutputStream getOutputStream() {
            return this.inputFails ? new OutputStream() {

                @Override
                public void write(int b) {
                }

                @Override
                public void close() throws IOException {
                    throw new IOException("the run already ended");
                }
            } : OutputStream.nullOutputStream();
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(this.output.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public InputStream getErrorStream() {
            return InputStream.nullInputStream();
        }

        @Override
        public int waitFor() {
            return this.exit;
        }

        @Override
        public boolean waitFor(long timeout, TimeUnit unit) throws InterruptedException {
            if (this.interrupts) {
                throw new InterruptedException("stopped");
            }
            return this.finishes;
        }

        @Override
        public int exitValue() {
            return this.exit;
        }

        @Override
        public void destroy() {
            this.destroyed = true;
        }

        @Override
        public Process destroyForcibly() {
            this.destroyed = true;
            return this;
        }

        @Override
        public Stream<ProcessHandle> descendants() {
            return Stream.empty();
        }
    }
}
