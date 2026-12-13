package com.davidparry.factory.config;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.model.ToolContext;

import com.davidparry.factory.adapter.agent.SessionCliTools;

import static org.assertj.core.api.Assertions.assertThat;

class CliConfigTest {

    @TempDir
    private Path sandbox;

    @Test
    void theBeanStartsAnUnconfiguredSessionWhenTheJarIsBlank() {
        SessionCliTools tools = new CliConfig().sessionCliTools(this.sandbox.toString(), "", "");

        assertThat(tools.runCommand("pwd", java.util.List.of(), new ToolContext(java.util.Map.of("factory.work",
                "session-a")))).isEqualTo("The session command server is not configured.");
        assertThat(this.sandbox.resolve("session-a")).isDirectory();
    }
}
