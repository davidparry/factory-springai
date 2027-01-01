package com.davidparry.factory.specmcp.project.runner;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.TddLog;
import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.project.Signatures.Run;
import com.davidparry.factory.specmcp.project.ToolPath;
import com.davidparry.factory.specmcp.project.Unit;

/**
 * One unit's tests, run with the command its ecosystem's definition gives and nothing a caller wrote:
 * started without a shell at the unit's build root, with only the environment the run settings pass,
 * stopped with every process it started when it passes the timeout, its JUnit XML reports read for the
 * counts and each test's outcome, and the outcome appended to the phase log. Only the reports the run
 * wrote are read: a report an earlier run left as it was, such as one for a test removed since, is not.
 * By default the build runs in a hardened container; host execution is an explicit opt-in. A host that
 * lacks what the build needs, or where runs are off, runs nothing and says so, so a person can run the
 * tests and confirm.
 */
public final class TestRunner {

    /** A run stopped at the timeout. */
    public static final String TIMEOUT = "timeout";

    /** A run in which the build ran no test. */
    public static final String NO_TESTS = "no-tests";

    /** No run: this host cannot run the unit's tests. */
    public static final String UNAVAILABLE = "unavailable";

    static final Duration DRAIN = Duration.ofSeconds(10);

    static final Duration CLOCK_SKEW = Duration.ofSeconds(2);

    private final Path root;

    private final RunSettings settings;

    private final Processes processes;

    private final Clock clock;

    /** Runs in the project at {@code root}, a real path, with {@code settings}, started by {@code processes}. */
    public TestRunner(Path root, RunSettings settings, Processes processes, Clock clock) {
        this.root = root;
        this.settings = settings;
        this.processes = processes;
        this.clock = clock;
    }

    /** Run the tests of {@code unit}, and log the phase the outcome leaves. */
    public Map<String, Object> run(Unit unit) {
        return run(unit, false);
    }

    /** Run the tests or the clean verification lifecycle of {@code unit}. */
    public Map<String, Object> run(Unit unit, boolean verify) {
        if (!unit.testable()) {
            throw new SpecException("Unit " + unit.id() + " is not one the factory runs tests for.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        if (verify) {
            body.put("verify", true);
        }
        if (!unit.build().runnable()) {
            body.put("status", UNAVAILABLE);
            body.put("missing", unit.build().missing());
            body.put("nextStep", "This host cannot run the tests (" + String.join("; ", unit.build().missing())
                    + "): a person runs them and confirms the result.");
            return body;
        }
        Run run = unit.ecosystem().run();
        if (verify && run.verify().isEmpty()) {
            throw new SpecException("Unit " + unit.id() + " has no verification command.");
        }
        List<String> shown = command(unit, run, unit.build().launcher(), verify);
        Map<Path, FileTime> left = reports(unit, run.reports());
        if (verify) {
            left.putAll(reports(unit, run.verifyReports()));
        }
        Instant started = this.clock.instant();
        Path work = this.root.resolve(unit.build().root()).normalize();
        Path docker = this.settings.docker()
                ? new ToolPath(this.settings.environment()).find("docker").orElse(Path.of("docker")) : null;
        String container = null;
        Process process;
        try {
            if (docker != null) {
                String stamp = Sandbox.stamp(this.root);
                if (!Sandbox.cached(this.root, stamp)) {
                    String fetch = Sandbox.name();
                    // Resolve the verification lifecycle now: a later GREEN run is offline, and the
                    // stamp follows the build files, so a test-only fetch would leave package plugins out.
                    List<String> resolve = run.verify().isEmpty() ? shown
                            : command(unit, run, unit.build().launcher(), true);
                    Map<String, Object> failed = fetch(unit, docker, work, resolve, stamp, fetch, started);
                    if (failed != null) {
                        return failed;
                    }
                }
                container = Sandbox.name();
                process = this.processes.start(Sandbox.launch(docker, this.root, work, Sandbox.offline(unit, shown),
                        Sandbox.image(unit), false, container, Sandbox.user(this.root)), work,
                        this.settings.environment());
            }
            else {
                process = this.processes.start(command(unit, run, unit.build().executable(), verify), work,
                        this.settings.environment());
            }
        }
        catch (IOException ex) {
            throw new SpecException("The tests of unit " + unit.id() + " did not start: " + ex.getMessage());
        }
        Output output = Output.read(process.getInputStream(), run.compileFailures());
        closeInput(process);
        boolean finished;
        try {
            finished = process.waitFor(remaining(started), TimeUnit.MILLISECONDS);
        }
        catch (InterruptedException ex) {
            stop(process, docker, container);
            Thread.currentThread().interrupt();
            throw new SpecException("The test run of unit " + unit.id() + " was interrupted and stopped.");
        }
        if (!finished) {
            stop(process, docker, container);
        }
        output.await(DRAIN);
        Reports reports = new Reports();
        List<String> passedTests = List.of();
        if (finished) {
            Instant since = started.minus(CLOCK_SKEW);
            Map<Path, FileTime> primary = reports(unit, run.reports());
            read(primary, left, since, reports);
            if (verify) {
                // Only the suites the ordinary run reads can prove that its RED tests passed.
                passedTests = reports.passedTests();
                Map<Path, FileTime> extra = reports(unit, run.verifyReports());
                extra.keySet().removeAll(primary.keySet());
                read(extra, left, since, reports);
            }
        }
        String status = status(finished, output.compiled(), reports, finished ? process.exitValue() : 0, verify);
        String phase = TddLog.record(this.root, reports.run(), status, this.clock.instant());
        body.put("status", status);
        body.put("runner", unit.build().launcher());
        body.put("command", String.join(" ", shown));
        body.put("compiled", output.compiled());
        body.put("exitCode", finished ? process.exitValue() : null);
        body.put("tests", reports.tests());
        body.put("failures", reports.failures());
        body.put("errors", reports.errors());
        body.put("skipped", reports.skipped());
        body.put("outcomes", reports.outcomes());
        body.put("failedTests", reports.failedTests());
        if (verify) {
            body.put("passedTests", passedTests);
        }
        body.put("phase", phase);
        if (TddLog.BROKEN.equals(status) || TIMEOUT.equals(status)) {
            body.put("output", output.tail());
        }
        body.put("nextStep", nextStep(status, verify));
        return body;
    }

    private static String status(boolean finished, boolean compiled, Reports reports, int exitCode, boolean verify) {
        if (!finished) {
            return TIMEOUT;
        }
        if (!compiled) {
            return TddLog.BROKEN;
        }
        if (reports.failures() + reports.errors() > 0) {
            return TddLog.FAILED;
        }
        if (exitCode != 0) {
            return TddLog.BROKEN;
        }
        int executed = reports.tests() - (verify ? reports.skipped() : 0);
        return executed == 0 ? NO_TESTS : TddLog.PASSED;
    }

    private String nextStep(String status, boolean verify) {
        return switch (status) {
            case TddLog.PASSED -> "Every test passed: the bar is GREEN.";
            case TddLog.FAILED -> "Tests failed: the bar is RED. Each failure should be the missing production code "
                    + "- a stub's UnsupportedOperationException or a failed assertion - never a mistake in the test.";
            case TddLog.BROKEN -> verify ? "Build verification failed: read output for the build or gate failure."
                    : "The build broke before its tests finished: read output, fix the test sources or "
                            + "the setup, and run the tests again.";
            case TIMEOUT -> "The run passed the " + this.settings.timeout().toSeconds() + "-second limit and was "
                    + "stopped with every process it started.";
            default -> "The build ran no test: call project_inspect to see whether the test runner is wired.";
        };
    }

    static List<String> command(Unit unit, Run run, String launcher, boolean verify) {
        String module = Path.of(unit.build().root()).normalize().relativize(Path.of(unit.dir()).normalize())
            .toString();
        List<String> command = new ArrayList<>();
        for (String part : verify ? run.verify() : run.test()) {
            if ("{launcher}".equals(part)) {
                command.add(launcher);
            }
            else if (!"{module}".equals(part)) {
                command.add(part);
            }
            else if (!module.isEmpty()) {
                run.module().forEach(argument -> command.add(argument.replace("{module}", module)));
            }
        }
        return command;
    }

    /** Each report the patterns match in {@code unit} now, with the time it was last written. */
    private Map<Path, FileTime> reports(Unit unit, List<String> patterns) {
        Map<Path, FileTime> found = new LinkedHashMap<>();
        for (String glob : patterns) {
            Path pattern = this.root.resolve(unit.dir()).resolve(glob).normalize();
            Path directory = pattern.getParent();
            String name = pattern.getFileName().toString();
            if ("*".equals(directory.getFileName().toString())) {
                collectSuites(directory.getParent(), name, found);
            }
            else {
                collect(directory, name, found);
            }
        }
        return found;
    }

    private static void collectSuites(Path directory, String glob, Map<Path, FileTime> found) {
        try (DirectoryStream<Path> suites = Files.newDirectoryStream(directory, Files::isDirectory)) {
            for (Path suite : suites) {
                collect(suite, glob, found);
            }
        }
        catch (IOException ex) {
            // No suites directory adds no report.
        }
    }

    private static void collect(Path directory, String glob, Map<Path, FileTime> found) {
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, glob)) {
            for (Path report : files) {
                found.put(report, Files.getLastModifiedTime(report));
            }
        }
        catch (IOException ex) {
            // No report directory adds no report.
        }
    }

    /** Reads each report written since {@code since} that is not one of {@code left} as it was before the run. */
    private static void read(Map<Path, FileTime> now, Map<Path, FileTime> left, Instant since, Reports reports) {
        now.forEach((report, written) -> {
            if (!written.toInstant().isBefore(since) && !written.equals(left.get(report))) {
                try {
                    reports.add(Files.readString(report));
                }
                catch (IOException ex) {
                    // A report that cannot be read adds no test.
                }
            }
        });
    }

    private static void closeInput(Process process) {
        try {
            process.getOutputStream().close();
        }
        catch (IOException ex) {
            // The run ended before its input was closed.
        }
    }

    /**
     * Fetch dependencies into the checkout cache. {@code null} when the fetch succeeded; otherwise the
     * unavailable-style body of a fetch that timed out or broke, already logged.
     */
    private Map<String, Object> fetch(Unit unit, Path docker, Path work, List<String> shown, String stamp,
            String container, Instant started) throws IOException {
        Process process = this.processes.start(Sandbox.launch(docker, this.root, work,
                Sandbox.fetch(unit, shown, stamp), Sandbox.image(unit), true, container, Sandbox.user(this.root)),
                work, this.settings.environment());
        Output output = Output.read(process.getInputStream(), unit.ecosystem().run().compileFailures());
        closeInput(process);
        boolean finished;
        try {
            finished = process.waitFor(remaining(started), TimeUnit.MILLISECONDS);
        }
        catch (InterruptedException ex) {
            stop(process, docker, container);
            Thread.currentThread().interrupt();
            throw new SpecException("The test run of unit " + unit.id() + " was interrupted and stopped.");
        }
        if (!finished) {
            stop(process, docker, container);
        }
        output.await(DRAIN);
        if (finished && process.exitValue() == 0) {
            return null;
        }
        String status = finished ? TddLog.BROKEN : TIMEOUT;
        String phase = TddLog.record(this.root, Map.of("tests", 0, "failures", 0, "errors", 0, "skipped", 0), status,
                this.clock.instant());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        body.put("status", status);
        body.put("runner", unit.build().launcher());
        body.put("command", String.join(" ", shown));
        body.put("compiled", output.compiled());
        body.put("exitCode", finished ? process.exitValue() : null);
        body.put("tests", 0);
        body.put("failures", 0);
        body.put("errors", 0);
        body.put("skipped", 0);
        body.put("outcomes", List.of());
        body.put("failedTests", List.of());
        body.put("phase", phase);
        body.put("output", output.tail());
        body.put("nextStep", nextStep(status, false));
        return body;
    }

    private long remaining(Instant started) {
        long left = this.settings.timeout().toMillis() - Duration.between(started, this.clock.instant()).toMillis();
        return Math.max(left, 1);
    }

    private void stop(Process process, Path docker, String container) {
        if (docker != null) {
            try {
                Process killer = this.processes.start(Sandbox.kill(docker, container), this.root,
                        this.settings.environment());
                killer.waitFor(DRAIN.toMillis(), TimeUnit.MILLISECONDS);
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            catch (IOException ex) {
                // The container is already gone, or docker is not there to stop it.
            }
        }
        kill(process);
    }

    private static void kill(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }
}
