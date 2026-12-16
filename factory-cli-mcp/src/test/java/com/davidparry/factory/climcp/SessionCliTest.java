package com.davidparry.factory.climcp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionCliTest {

    @TempDir
    private Path sandbox;

    @Test
    void aCommandRunsInsideTheSessionDirectoryAndNowhereElse() throws Exception {
        Path session = this.sandbox.resolve("session-a");
        Path other = this.sandbox.resolve("session-b");
        Files.createDirectories(other);
        SessionCli cli = SessionCli.local(session.toString());

        assertThat(cli.run("mkdir", List.of("inside"))).isEmpty();
        assertThat(session.resolve("inside")).isDirectory();
        assertThat(cli.run("pwd", List.of()).strip()).isEqualTo(session.toRealPath().toString());

        assertThatThrownBy(() -> cli.run("mkdir", List.of(other.resolve("nope").toString())))
                .isInstanceOf(IllegalArgumentException.class).hasMessage(SessionCli.OUTSIDE);
        assertThatThrownBy(() -> cli.run("mkdir", List.of("../session-b"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
        assertThatThrownBy(() -> cli.run("mkdir", List.of("/tmp/factory-cli-outside"))).isInstanceOf(
                IllegalArgumentException.class).hasMessage(SessionCli.OUTSIDE);
        assertThat(other.resolve("nope")).doesNotExist();
        assertThat(Path.of("/tmp/factory-cli-outside")).doesNotExist();
    }

    @Test
    void aSymlinkThatLeavesTheSessionIsRefused(@TempDir Path outside) throws Exception {
        Path session = Files.createDirectories(this.sandbox.resolve("session-a"));
        Files.createSymbolicLink(session.resolve("escape"), outside);
        SessionCli cli = SessionCli.local(session.toString());

        assertThatThrownBy(() -> cli.run("ls", List.of("escape"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
        assertThatThrownBy(() -> cli.run("ls", List.of("escape/file"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
        assertThatThrownBy(() -> cli.run("ls", List.of("--file=escape"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
    }

    @Test
    void aShellAndAProgramOutsideTheSessionAreRefused() throws Exception {
        SessionCli cli = SessionCli.local(this.sandbox.resolve("session-a").toString());

        assertThatThrownBy(() -> cli.run("bash", List.of("-c", "pwd"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A shell cannot run in the session directory.");
        assertThatThrownBy(() -> cli.run("./bash", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A shell cannot run in the session directory.");
        assertThatThrownBy(() -> cli.run("/bin/ls", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
        assertThatThrownBy(() -> cli.run("./missing-tool", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("./missing-tool could not be run.");
        assertThatThrownBy(() -> cli.run("a\\b", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("a\\b could not be run.");
        assertThatThrownBy(() -> cli.run("ls", List.of("--file=/etc/passwd"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
    }

    @Test
    void aRelativePathInsideTheSessionIsAllowed() throws Exception {
        Path session = this.sandbox.resolve("session-a");
        SessionCli cli = SessionCli.local(session.toString());

        assertThat(cli.run("mkdir", List.of("nested"))).isEmpty();
        assertThat(cli.run("mkdir", List.of("nested/leaf"))).isEmpty();
        assertThat(session.resolve("nested").resolve("leaf")).isDirectory();
        assertThat(cli.run("ls", List.of("-n"))).contains("nested");
        assertThat(cli.run("ls", List.of(session.resolve("nested").toString()))).contains("leaf");
        assertThat(cli.run("ls", List.of("foo..bar"))).startsWith("Exit");
        assertThatThrownBy(() -> cli.run("ls", List.of("foo/../../etc"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
        assertThatThrownBy(() -> cli.run("ls", List.of("a\u0000b"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);
    }

    @Test
    void aFlagThatNamesAFileInsideTheSessionIsAllowed() throws Exception {
        Path session = this.sandbox.resolve("session-a");
        SessionCli cli = SessionCli.local(session.toString());
        Files.createDirectories(session);

        assertThat(cli.run("mkdir", List.of("--", "kept"))).isEmpty();
        Files.writeString(session.resolve("notes.txt"), "kept");
        assertThat(cli.run("ls", List.of("file=notes.txt"))).contains("notes.txt");
        assertThat(cli.run("ls", List.of("--out="))).startsWith("Exit");
        assertThat(cli.run("ls", List.of("a\\b"))).startsWith("Exit");
    }

    @Test
    void aBlankCommandOrACommandWithASpaceIsRefused() {
        SessionCli cli = SessionCli.local(this.sandbox.resolve("session-a").toString());

        assertThatThrownBy(() -> cli.run("  ", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A command is required.");
        assertThatThrownBy(() -> cli.run(null, null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A command is required.");
        assertThatThrownBy(() -> cli.run("echo hi", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A command is one program name.");
        assertThatThrownBy(() -> cli.run("ls", java.util.Arrays.asList((String) null))).isInstanceOf(
                IllegalArgumentException.class).hasMessage(SessionCli.OUTSIDE);
    }

    @Test
    void aMissingSessionDirectoryAndAFileInItsPlaceAreRefused() throws Exception {
        Path missing = this.sandbox.resolve("missing");
        SessionCli cli = new SessionCli(missing, Duration.ofSeconds(5), ProcessBuilder::start);

        assertThatThrownBy(() -> cli.run("ls", List.of("notes"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SessionCli.OUTSIDE);

        Path file = this.sandbox.resolve("not-a-directory");
        Files.writeString(file, "x");
        assertThatThrownBy(() -> SessionCli.local(file.toString())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The session directory could not be created.");
        assertThatThrownBy(() -> SessionCli.local("  ")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CLI_MCP_ROOT is required.");
        assertThatThrownBy(() -> SessionCli.local(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CLI_MCP_ROOT is required.");
    }

    @Test
    void aNonZeroExitKeepsTheErrorTextAndAnEmptyErrorKeepsTheOutput() {
        Path session = this.sandbox.resolve("session-a");
        SessionCli cli = new SessionCli(session, Duration.ofSeconds(5), builder -> new ScriptedProcess(2, "", "no"));

        assertThat(cli.run("ls", List.of())).isEqualTo("Exit 2.\nno");

        SessionCli quiet = new SessionCli(session, Duration.ofSeconds(5), builder -> new ScriptedProcess(3, "out", ""));
        assertThat(quiet.run("ls", List.of())).isEqualTo("Exit 3.\nout");
    }

    @Test
    void outputPastTheCapIsDroppedWhileTheProgramRunsToItsEnd() throws Exception {
        Path session = Files.createDirectories(this.sandbox.resolve("session-a"));
        Files.write(session.resolve("big.txt"), new byte[2_000_000]);
        SessionCli cli = new SessionCli(session, Duration.ofSeconds(30), ProcessBuilder::start);

        String note = "\n[Output cut to 1048576 bytes; 951424 more were dropped.]";
        assertThat(cli.run("cat", List.of("big.txt"))).endsWith(note).hasSize(SessionCli.MAX_OUTPUT_BYTES + note.length());

        SessionCli failing = new SessionCli(session, Duration.ofSeconds(5),
                builder -> new ScriptedProcess(1, "", "e".repeat(SessionCli.MAX_OUTPUT_BYTES + 5)));
        assertThat(failing.run("ls", List.of())).as("an error past the cap is cut the same way")
                .endsWith("e\n[Output cut to 1048576 bytes; 5 more were dropped.]");
    }

    @Test
    void outputAtTheCapIsKeptWhole() {
        Path session = this.sandbox.resolve("session-a");
        String whole = "o".repeat(SessionCli.MAX_OUTPUT_BYTES);
        SessionCli cli = new SessionCli(session, Duration.ofSeconds(5), builder -> new ScriptedProcess(0, whole, ""));

        assertThat(cli.run("ls", List.of())).isEqualTo(whole);
    }

    @Test
    void theWorkingDirectoryPassedToTheProcessIsTheSessionDirectory() throws Exception {
        Path session = Files.createDirectories(this.sandbox.resolve("session-a"));
        AtomicReference<Path> cwd = new AtomicReference<>();
        SessionCli cli = new SessionCli(session, Duration.ofSeconds(5), builder -> {
            cwd.set(builder.directory().toPath());
            return new ScriptedProcess(0, "ok", "");
        });

        assertThat(cli.run("ls", List.of())).isEqualTo("ok");
        assertThat(cwd.get()).isEqualTo(session.toRealPath());
    }

    @Test
    void aMissingProgramIsRefused() {
        SessionCli cli = SessionCli.local(this.sandbox.resolve("session-a").toString());

        assertThatThrownBy(() -> cli.run("factory-cli-mcp-missing-command", List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("factory-cli-mcp-missing-command could not be run.");
    }

    @Test
    void aCommandThatRunsTooLongIsStopped() throws Exception {
        Path session = Files.createDirectories(this.sandbox.resolve("session-a"));
        SessionCli cli = new SessionCli(session, Duration.ofMillis(200), ProcessBuilder::start);

        assertThatThrownBy(() -> cli.run("sleep", List.of("5"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The command timed out.");
    }

    @Test
    void anInterruptedCommandIsRefused() throws Exception {
        Path session = Files.createDirectories(this.sandbox.resolve("session-a"));
        SessionCli cli = new SessionCli(session, Duration.ofSeconds(30), builder -> new HeldProcess(false, true));

        assertThatThrownBy(() -> cli.run("ls", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The command was interrupted.");
        assertThat(Thread.interrupted()).isTrue();
    }

    @Test
    void aStreamThatCannotBeReadIsRefused() throws Exception {
        Path session = Files.createDirectories(this.sandbox.resolve("session-a"));
        SessionCli cli = new SessionCli(session, Duration.ofSeconds(30), builder -> new HeldProcess(true, false));

        assertThatThrownBy(() -> cli.run("ls", List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("ls could not be read.");
    }

    @Test
    void theToolRefusesAMissingDirectoryAndRunsInsideTheOneItWasGiven() {
        assertThatThrownBy(() -> new CliTools(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The session directory is missing.");

        SessionCli cli = SessionCli.local(this.sandbox.resolve("session-a").toString());
        CliTools tools = new CliTools(cli);

        assertThat(tools.runCommand("mkdir", List.of("from-tool"))).isEmpty();
        assertThat(cli.root().resolve("from-tool")).isDirectory();
        assertThat(tools.runCommand("pwd", null).strip()).isEqualTo(cli.root().toString());
        assertThatThrownBy(() -> tools.runCommand("mkdir", List.of("../outside"))).isInstanceOf(
                IllegalArgumentException.class).hasMessage(SessionCli.OUTSIDE);
    }

    private static final class ScriptedProcess extends Process {

        private final int exit;

        private final String out;

        private final String error;

        private ScriptedProcess(int exit, String out, String error) {
            this.exit = exit;
            this.out = out;
            this.error = error;
        }

        @Override
        public OutputStream getOutputStream() {
            return OutputStream.nullOutputStream();
        }

        @Override
        public InputStream getInputStream() {
            return new java.io.ByteArrayInputStream(this.out.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        @Override
        public InputStream getErrorStream() {
            return new java.io.ByteArrayInputStream(this.error.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        @Override
        public int waitFor() {
            return this.exit;
        }

        @Override
        public boolean waitFor(long timeout, TimeUnit unit) {
            return true;
        }

        @Override
        public int exitValue() {
            return this.exit;
        }

        @Override
        public void destroy() {
        }
    }

    private static final class HeldProcess extends Process {

        private final boolean finished;

        private final boolean interrupt;

        private HeldProcess(boolean finished, boolean interrupt) {
            this.finished = finished;
            this.interrupt = interrupt;
        }

        @Override
        public OutputStream getOutputStream() {
            return OutputStream.nullOutputStream();
        }

        @Override
        public InputStream getInputStream() {
            return this.finished ? throwing() : InputStream.nullInputStream();
        }

        @Override
        public InputStream getErrorStream() {
            return InputStream.nullInputStream();
        }

        @Override
        public int waitFor() {
            return 0;
        }

        @Override
        public boolean waitFor(long timeout, TimeUnit unit) throws InterruptedException {
            if (this.interrupt) {
                throw new InterruptedException("stopped");
            }
            return this.finished;
        }

        @Override
        public int exitValue() {
            return 0;
        }

        @Override
        public void destroy() {
        }

        private static InputStream throwing() {
            return new InputStream() {
                @Override
                public int read() throws IOException {
                    throw new IOException("closed");
                }
            };
        }
    }
}
