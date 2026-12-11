package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcessCommandsTest {

    @Test
    void anAnonymousCommandTurnsPromptingOff() {
        GitWorkspace.CommandResult result = new ProcessCommands().run(
                List.of("sh", "-c", "printf %s \"$GIT_TERMINAL_PROMPT\""), true);

        assertThat(result.exit()).isZero();
        assertThat(result.out()).isEqualTo("0");
    }

    @Test
    void aFailingCommandKeepsItsErrorText() {
        GitWorkspace.CommandResult result = new ProcessCommands().run(List.of("sh", "-c", "echo no >&2; exit 2"), false);

        assertThat(result.exit()).isEqualTo(2);
        assertThat(result.err()).contains("no");
    }

    @Test
    void aMissingCommandIsRefused() {
        assertThatThrownBy(() -> new ProcessCommands().run(List.of("factory-git-mcp-missing-command"), false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("factory-git-mcp-missing-command could not be run.");
    }

    @Test
    void aCommandThatRunsTooLongIsStopped() {
        assertThatThrownBy(() -> new ProcessCommands(Duration.ofMillis(200)).run(List.of("sh", "-c", "sleep 5"), false))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The command timed out.");
    }

    @Test
    void anInterruptedCommandIsRefused() {
        ProcessCommands commands = new ProcessCommands(Duration.ofSeconds(30), builder -> new HeldProcess(false, true));

        assertThatThrownBy(() -> commands.run(List.of("git", "status"), false)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The command was interrupted.");
        assertThat(Thread.interrupted()).isTrue();
    }

    @Test
    void aStreamThatCannotBeReadIsRefused() {
        ProcessCommands commands = new ProcessCommands(Duration.ofSeconds(30), builder -> new HeldProcess(true, false));

        assertThatThrownBy(() -> commands.run(List.of("git", "status"), false)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("git could not be read.");
    }

    /** A process whose streams and wait are chosen by the test. */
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
