package com.davidparry.factory.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.adapter.agent.SpecJar;

/**
 * {@code factory.spec}: the factory-spec-mcp jar each checkout's spec server runs, the one bundled in the
 * application unless {@code jar} names another, and how long a server may go without a call before it is
 * closed, ten minutes unless {@code idle} names a positive duration.
 */
@ConfigurationProperties("factory.spec")
public record SpecProperties(String jar, Duration idle) {

    static final Duration IDLE = Duration.ofMinutes(10);

    public SpecProperties {
        jar = jar == null || jar.isBlank() ? SpecJar.BUNDLED : jar.strip();
        idle = idle == null || !idle.isPositive() ? IDLE : idle;
    }
}
