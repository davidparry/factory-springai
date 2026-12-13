package com.davidparry.factory.adapter.cli;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CliSessionsTest {

    @TempDir
    private Path sandbox;

    @Test
    void theOpenerReceivesThatSessionDirectoryAndIsReused() {
        AtomicReference<Path> opened = new AtomicReference<>();
        AtomicInteger starts = new AtomicInteger();
        CliSessions sessions = new CliSessions(this.sandbox, directory -> {
            starts.incrementAndGet();
            opened.set(directory);
            return (command, arguments) -> command + " " + arguments;
        });
        WorkId session = new WorkId("session-a");

        assertThat(sessions.run(session, "pwd", List.of())).isEqualTo("pwd []");
        assertThat(sessions.run(session, "ls", null)).isEqualTo("ls null");
        assertThat(starts).hasValue(1);
        assertThat(opened.get()).isEqualTo(this.sandbox.resolve("session-a").toAbsolutePath().normalize());
        assertThat(opened.get().getFileName().toString()).isEqualTo("session-a");
        assertThat(opened.get().getParent()).isEqualTo(this.sandbox.toAbsolutePath().normalize());

        AtomicReference<Path> sibling = new AtomicReference<>();
        CliSessions other = new CliSessions(this.sandbox, directory -> {
            sibling.set(directory);
            return (command, arguments) -> "other";
        });
        assertThat(other.run(new WorkId("session-b"), "pwd", List.of())).isEqualTo("other");
        assertThat(sibling.get().getFileName().toString()).isEqualTo("session-b");
    }

    @Test
    void aSessionIdThatIsNotOneSegmentIsRefused() throws Exception {
        CliSessions sessions = new CliSessions(this.sandbox, directory -> {
            throw new AssertionError("no server for " + directory);
        });

        assertThatThrownBy(() -> sessions.directory(new WorkId("."))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(CliSessions.SEGMENT);
        assertThatThrownBy(() -> sessions.directory(new WorkId(".."))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(CliSessions.SEGMENT);
        assertThatThrownBy(() -> sessions.directory(new WorkId("session-a/../session-b")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage(CliSessions.SEGMENT);
        assertThatThrownBy(() -> sessions.directory(new WorkId("a\\b"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage(CliSessions.SEGMENT);
        assertThat(sessions.directory(new WorkId("session-a"))).isDirectory();

        Path file = this.sandbox.resolve("not-a-directory");
        Files.writeString(file, "x");
        CliSessions blocked = new CliSessions(file, directory -> (command, arguments) -> "no");
        assertThatThrownBy(() -> blocked.directory(new WorkId("session-a"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The session directory could not be created.");
    }

    @Test
    void aBlankCommandOrJarDoesNotStartAServer() {
        assertThat(CliSessions.configured(null, "cli.jar")).isFalse();
        assertThat(CliSessions.configured("  ", "cli.jar")).isFalse();
        assertThat(CliSessions.configured("java", null)).isFalse();
        assertThat(CliSessions.configured("java", " ")).isFalse();
        assertThat(CliSessions.configured("java", "cli.jar")).isTrue();

        Path fallback = Path.of("target/agent-sandbox").toAbsolutePath().normalize();
        assertThat(CliSessions.start(null, "", null).sandbox()).isEqualTo(fallback);
        assertThat(CliSessions.start("  ", "java", "").sandbox()).isEqualTo(fallback);
        assertThat(CliSessions.start(this.sandbox.toString(), "java", "cli.jar").sandbox())
                .isEqualTo(this.sandbox.toAbsolutePath().normalize());

        CliSessions sessions = CliSessions.start(this.sandbox.toString(), "", "");
        assertThat(sessions.run(new WorkId("session-a"), "pwd", List.of()))
                .isEqualTo("The session command server is not configured.");
        assertThat(this.sandbox.resolve("session-a")).isDirectory();
    }
}
