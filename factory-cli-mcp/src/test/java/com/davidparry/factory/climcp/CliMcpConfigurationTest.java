package com.davidparry.factory.climcp;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CliMcpConfigurationTest {

    @TempDir
    private Path sandbox;

    @Test
    void theSessionDirectoryComesFromTheEnvironmentAndABlankValueIsRefused(@TempDir Path directory) throws Exception {
        String configured = System.getenv("CLI_MCP_ROOT");
        if (configured == null || configured.isBlank()) {
            assertThatThrownBy(() -> new CliMcpConfiguration().sessionCli()).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("CLI_MCP_ROOT is required.");
        }
        else {
            Path configuredRoot = Path.of(configured);
            Files.createDirectories(configuredRoot);
            assertThat(new CliMcpConfiguration().sessionCli().root()).isEqualTo(configuredRoot.toRealPath());
        }
        assertThat(SessionCli.local(directory.toString()).root()).isEqualTo(directory.toRealPath());
        assertThat(this.sandbox).isDirectory();
    }
}
