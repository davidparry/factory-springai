package com.davidparry.factory.backend;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;

import org.jspecify.annotations.Nullable;

/** The modules packaged with the application, core first and the rest by name. */
public final class FactoryModules {

    private final List<FactoryModule> modules;

    private FactoryModules(Collection<FactoryModule> modules) {
        this.modules = modules.stream()
            .sorted(Comparator.comparing((FactoryModule module) -> !CoreModule.NAME.equals(module.name()))
                .thenComparing(FactoryModule::name))
            .toList();
    }

    /** Every module listed in {@code META-INF/services} on {@code classLoader}'s classpath. */
    public static FactoryModules load(@Nullable ClassLoader classLoader) {
        List<FactoryModule> found = new ArrayList<>();
        ServiceLoader.load(FactoryModule.class, classLoader != null ? classLoader : FactoryModules.class.getClassLoader())
            .forEach(found::add);
        return new FactoryModules(found);
    }

    public static FactoryModules of(FactoryModule... modules) {
        return new FactoryModules(List.of(modules));
    }

    public List<FactoryModule> all() {
        return this.modules;
    }

    /** The packaged technology modules' names; core is always there, so it is left out. */
    public List<String> names() {
        return this.modules.stream().map(FactoryModule::name).filter(name -> !CoreModule.NAME.equals(name)).toList();
    }

    /** Every backend some module provides for {@code component}. */
    public Set<String> backends(BackendComponent component) {
        Set<String> backends = new LinkedHashSet<>();
        this.modules.forEach(module -> backends.addAll(module.backends(component)));
        return backends;
    }

    public boolean provides(BackendComponent component, String backend) {
        return backends(component).contains(backend);
    }

    /** The components some module provides {@code backend} for; empty when no module knows it. */
    public Set<BackendComponent> components(String backend) {
        Set<BackendComponent> components = EnumSet.noneOf(BackendComponent.class);
        for (BackendComponent component : BackendComponent.values()) {
            if (provides(component, backend)) {
                components.add(component);
            }
        }
        return components;
    }

    /**
     * Whether {@code autoConfiguration} should run: it belongs to no module, or to one with a
     * backend in {@code inUse}.
     */
    public boolean wanted(String autoConfiguration, Set<String> inUse) {
        List<FactoryModule> owners = this.modules.stream().filter(module -> owns(module, autoConfiguration)).toList();
        return owners.isEmpty() || owners.stream().anyMatch(module -> usesAny(module, inUse));
    }

    private static boolean usesAny(FactoryModule module, Set<String> inUse) {
        for (BackendComponent component : BackendComponent.values()) {
            if (module.backends(component).stream().anyMatch(inUse::contains)) {
                return true;
            }
        }
        return false;
    }

    private static boolean owns(FactoryModule module, String autoConfiguration) {
        return module.autoConfigurations()
            .stream()
            .anyMatch(entry -> entry.endsWith(".") ? autoConfiguration.startsWith(entry)
                    : autoConfiguration.equals(entry));
    }
}
