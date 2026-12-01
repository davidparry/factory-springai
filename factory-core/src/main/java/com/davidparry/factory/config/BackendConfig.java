package com.davidparry.factory.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ResourceLoader;

import com.davidparry.factory.adapter.memory.ObservedMemoryStorePostProcessor;
import com.davidparry.factory.backend.BackendCheck;
import com.davidparry.factory.backend.BackendInfoContributor;
import com.davidparry.factory.backend.BackendSelection;
import com.davidparry.factory.backend.FactoryModules;
import com.davidparry.factory.domain.memory.MemoryListener;

/**
 * Backend selection: the startup check that every selected backend is packaged, the listeners every
 * board store gets whichever module built it, and what {@code /actuator/info} reports about modules
 * and backends.
 */
@Configuration(proxyBeanMethods = false)
public class BackendConfig {

    /** Checks every selected backend against the packaged modules before any other bean is built. */
    @Bean
    static BackendCheck backendCheck() {
        return new BackendCheck();
    }

    /**
     * Wraps whichever {@code MemoryStore} a module declares, so every {@link MemoryListener} hears
     * its writes.
     */
    @Bean
    static ObservedMemoryStorePostProcessor observedMemoryStores(ObjectProvider<MemoryListener> listeners) {
        return new ObservedMemoryStorePostProcessor(listeners);
    }

    @Bean
    BackendInfoContributor backendInfoContributor(Environment environment, ResourceLoader resources) {
        return new BackendInfoContributor(BackendSelection.from(environment),
                FactoryModules.load(resources.getClassLoader()));
    }
}
