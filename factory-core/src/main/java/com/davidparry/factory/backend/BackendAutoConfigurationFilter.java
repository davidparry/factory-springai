package com.davidparry.factory.backend;

import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanClassLoaderAware;
import org.springframework.boot.autoconfigure.AutoConfigurationImportFilter;
import org.springframework.boot.autoconfigure.AutoConfigurationMetadata;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;

/**
 * Leaves out the Spring Boot auto-configuration a module's technology brings, such as the
 * DataSource and Flyway for jdbc, unless some component uses one of that module's backends. A
 * packaged module nobody selected then opens no connection and reports no health, so no profile
 * has to list exclusions.
 */
public final class BackendAutoConfigurationFilter
        implements AutoConfigurationImportFilter, EnvironmentAware, BeanClassLoaderAware {

    private static final Logger log = LoggerFactory.getLogger(BackendAutoConfigurationFilter.class);

    private Environment environment;

    private ClassLoader classLoader;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void setBeanClassLoader(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    @Override
    public boolean[] match(@Nullable String[] autoConfigurationClasses, AutoConfigurationMetadata metadata) {
        FactoryModules modules = FactoryModules.load(this.classLoader);
        Set<String> inUse = BackendSelection.from(this.environment).inUse();
        boolean[] matches = new boolean[autoConfigurationClasses.length];
        for (int i = 0; i < autoConfigurationClasses.length; i++) {
            String candidate = autoConfigurationClasses[i];
            matches[i] = candidate == null || modules.wanted(candidate, inUse);
            if (!matches[i]) {
                log.debug("Left out {}: no component uses its module's backends", candidate);
            }
        }
        return matches;
    }
}
