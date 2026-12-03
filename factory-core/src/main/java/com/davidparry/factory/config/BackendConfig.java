package com.davidparry.factory.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ResourceLoader;

import com.davidparry.factory.backend.BackendCheck;
import com.davidparry.factory.backend.BackendInfoContributor;
import com.davidparry.factory.backend.BackendSelection;
import com.davidparry.factory.backend.FactoryModules;

/**
 * Backend selection: the startup check that every selected backend is packaged, and what
 * {@code /actuator/info} reports about modules and backends.
 */
@Configuration(proxyBeanMethods = false)
public class BackendConfig {

    /** Checks every selected backend against the packaged modules before any other bean is built. */
    @Bean
    static BackendCheck backendCheck() {
        return new BackendCheck();
    }

    @Bean
    BackendInfoContributor backendInfoContributor(Environment environment, ResourceLoader resources) {
        return new BackendInfoContributor(BackendSelection.from(environment),
                FactoryModules.load(resources.getClassLoader()));
    }
}
