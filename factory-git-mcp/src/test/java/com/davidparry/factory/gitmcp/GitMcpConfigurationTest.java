package com.davidparry.factory.gitmcp;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GitMcpConfigurationTest {

    @Test
    void theWorkspaceRootFollowsGitMcpRootOrTheHomeDirectory() {
        GitWorkspace workspace = new GitMcpConfiguration().gitWorkspace();
        String env = System.getenv("GIT_MCP_ROOT");
        Path expected = env == null || env.isBlank() ? Path.of(System.getProperty("user.home"), ".factory", "git-mcp")
                : Path.of(env);

        assertThat(workspace.root()).isEqualTo(expected.toAbsolutePath().normalize());
    }
}
