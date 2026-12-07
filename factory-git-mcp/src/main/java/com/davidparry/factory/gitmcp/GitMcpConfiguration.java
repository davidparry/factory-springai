package com.davidparry.factory.gitmcp;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The workspace the Git tools share. {@code GIT_MCP_ROOT} chooses its directory. Otherwise the
 * checkouts live under the user's {@code .factory/git-mcp} directory.
 */
@Configuration(proxyBeanMethods = false)
public class GitMcpConfiguration {

    @Bean
    GitWorkspace gitWorkspace() {
        return GitWorkspace.local(System.getenv("GIT_MCP_ROOT"), System.getProperty("user.home"));
    }
}
