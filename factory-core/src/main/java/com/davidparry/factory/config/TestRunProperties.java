package com.davidparry.factory.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.adapter.agent.StdioSpecClient;

/**
 * {@code factory.tests.run}: whether each checkout's spec server may run its tests, on unless
 * {@code enabled} is false, how long one run may take, four minutes unless {@code timeout} names a
 * positive duration, and whether the build runs in a container ({@code sandbox} {@code docker}, the
 * default) or on this host ({@code host}). A run has to end inside {@code factory.runs.step-deadline},
 * which is checked only between attempts. Where runs are off, Docker is missing, or host execution
 * lacks a JDK or the build tool, the unit step's run is unverified and a person confirms the tests.
 */
@ConfigurationProperties("factory.tests.run")
public record TestRunProperties(Boolean enabled, Duration timeout, String sandbox) {

    static final Duration TIMEOUT = Duration.ofMinutes(4);

    static final String DOCKER = "docker";

    static final String HOST = "host";

    public TestRunProperties {
        enabled = enabled == null || enabled;
        timeout = timeout == null || !timeout.isPositive() ? TIMEOUT : timeout;
        sandbox = HOST.equals(sandbox) ? HOST : DOCKER;
    }

    /** The runs these settings allow. */
    StdioSpecClient.Runs runs() {
        return new StdioSpecClient.Runs(this.enabled, this.timeout, this.sandbox);
    }
}
