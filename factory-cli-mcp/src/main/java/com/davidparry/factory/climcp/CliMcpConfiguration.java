package com.davidparry.factory.climcp;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The session directory this process may run commands in. {@code CLI_MCP_ROOT} is that directory,
 * chosen by the factory when it starts this process for one server session. A process without it
 * does not start, so a command cannot fall back to some other folder.
 */
@Configuration(proxyBeanMethods = false)
public class CliMcpConfiguration {

    @Bean
    SessionCli sessionCli() {
        String root = System.getenv("CLI_MCP_ROOT");
        return SessionCli.local(root);
    }
}
