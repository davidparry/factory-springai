package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.model.ToolContext;

import com.davidparry.factory.adapter.cli.CliSessions;

import static org.assertj.core.api.Assertions.assertThat;

class SessionCliToolsTest {

    @TempDir
    private Path sandbox;

    @Test
    void theToolUsesTheSessionOnTheContextAndRefusesACallWithoutOne() {
        CliSessions sessions = new CliSessions(this.sandbox, directory -> (command, arguments) -> directory.getFileName()
                + ":" + command);
        SessionCliTools tools = new SessionCliTools(sessions);
        ToolContext context = new ToolContext(Map.of(BoardTools.WORK_KEY, "session-a"));

        assertThat(tools.runCommand("pwd", List.of(), context)).isEqualTo("session-a:pwd");
        assertThat(tools.runCommand("pwd", null, new ToolContext(Map.of()))).isEqualTo(
                "The board is not available to this call.");
        assertThat(tools.runCommand("pwd", null, null)).isEqualTo("The board is not available to this call.");
        assertThat(tools.runCommand("pwd", null, new ToolContext(Map.of(BoardTools.WORK_KEY, "  ")))).isEqualTo(
                "The board is not available to this call.");
        assertThat(tools.runCommand("pwd", null, new ToolContext(Map.of(BoardTools.WORK_KEY, 4)))).isEqualTo(
                "The board is not available to this call.");
        assertThat(tools.runCommand("pwd", List.of(), new ToolContext(Map.of(BoardTools.WORK_KEY, "../session-b"))))
                .isEqualTo("The session id has to be one path segment.");
        assertThat(SessionCliTools.none().runCommand("pwd", List.of(), context))
                .isEqualTo(SessionCliTools.NOT_CONFIGURED);
    }

    @Test
    void anUnconfiguredServerAnswersWithoutLeavingItsSession() {
        SessionCliTools tools = new SessionCliTools(CliSessions.start(this.sandbox.toString(), "", ""));
        ToolContext context = new ToolContext(Map.of(BoardTools.WORK_KEY, "session-a"));

        assertThat(tools.runCommand("pwd", List.of(), context)).isEqualTo(SessionCliTools.NOT_CONFIGURED);
        assertThat(this.sandbox.resolve("session-a")).isDirectory();
    }
}
