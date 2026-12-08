package com.davidparry.factory.testsupport;

import java.util.Optional;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.davidparry.factory.domain.readiness.SessionRepositories;

/**
 * Scripted runs name a repository and have no git server. The catalog step still runs; checkout is
 * covered by the factory-core tests.
 */
@TestConfiguration(proxyBeanMethods = false)
public class NoCheckout {

    @Bean
    @Primary
    SessionRepositories openRepositories() {
        return board -> Optional.empty();
    }
}
