package com.davidparry.factory.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.agent.SessionCliTools;
import com.davidparry.factory.adapter.cli.CliSessions;

/**
 * The command tool. Each session gets its own server, rooted at {@code factory.sandbox.root}
 * plus the server session id, when {@code factory.cli.command} and {@code factory.cli.jar} are set.
 */
@Configuration(proxyBeanMethods = false)
public class CliConfig {

    @Bean
    SessionCliTools sessionCliTools(@Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox,
            @Value("${factory.cli.command:}") String command, @Value("${factory.cli.jar:}") String jar) {
        return new SessionCliTools(CliSessions.start(sandbox, command, jar));
    }
}
