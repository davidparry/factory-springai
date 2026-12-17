package com.davidparry.factory.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.memory.v2.compose}: the agents whose prompts hold what their packs' staged blocks
 * offer. Every other agent's manifest names that memory as shadow.
 *
 * @param agents agent ids, such as {@code readiness}; one that names no pack stops the factory
 */
@ConfigurationProperties("factory.memory.v2.compose")
public record ComposeProperties(List<String> agents) {

    public ComposeProperties {
        agents = agents == null ? List.of() : List.copyOf(agents);
    }
}
