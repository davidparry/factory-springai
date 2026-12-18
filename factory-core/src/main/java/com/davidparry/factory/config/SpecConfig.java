package com.davidparry.factory.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.agent.SpecJar;
import com.davidparry.factory.adapter.agent.SpecSessions;

/**
 * The spec server. Each checkout gets its own factory-spec-mcp process rooted at it, started from the
 * jar {@code factory.spec.jar} names, the one bundled in the application by default, when a step first
 * asks for its tools. A server that goes {@code factory.spec.idle} without a call is closed and started
 * again on the next one, and every server is closed with the application. A checkout whose server does
 * not start blocks the catalog step, the first step that writes requirements, with the reason. Each
 * server runs its checkout's tests for the testing steps as {@code factory.tests.run} allows.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ SpecProperties.class, TestRunProperties.class })
public class SpecConfig {

    @Bean(destroyMethod = "close")
    SpecSessions specSessions(SpecProperties properties, TestRunProperties runs) {
        return SpecSessions.start(new SpecJar(properties.jar()), properties.idle(), runs.runs());
    }
}
