package com.davidparry.factory.gitmcp;

import java.time.Duration;
import java.util.List;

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
}
