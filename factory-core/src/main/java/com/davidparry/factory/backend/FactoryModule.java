package com.davidparry.factory.backend;

import java.util.Set;

/**
 * What one packaged module provides. A module lists its implementation in
 * {@code META-INF/services/com.davidparry.factory.backend.FactoryModule}; the startup check, the
 * auto-configuration filter and {@code /actuator/info} read every listed module. Implementations
 * need a public no-argument constructor.
 */
public interface FactoryModule {

    /** The module's short name, such as {@code jdbc}: the one {@code -Dwith-<name>} includes. */
    String name();

    /** The backends this module provides for {@code component}; empty when it provides none. */
    Set<String> backends(BackendComponent component);

    /**
     * Spring Boot auto-configuration this module's technology brings, as class names or package
     * prefixes ending in {@code .}. It runs only when some component uses one of this module's
     * backends, so a packaged but unused module opens no connection.
     */
    default Set<String> autoConfigurations() {
        return Set.of();
    }
}
