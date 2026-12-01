package com.davidparry.factory.backend;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.BeanClassLoaderAware;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;

/**
 * Stops startup when a setting names a backend no packaged module provides for its component,
 * before any bean is built, so the failure names the setting rather than a bean nobody declared.
 */
public final class BackendCheck implements BeanFactoryPostProcessor, EnvironmentAware, BeanClassLoaderAware, Ordered {

    /** Backends whose module has another name; every other backend shares its module's name. */
    private static final Map<String, String> MODULES = Map.of("dynamodb", "aws", "firestore", "gcp", "cosmos", "azure");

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
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        verify(BackendSelection.from(this.environment), FactoryModules.load(this.classLoader));
    }

    /**
     * Checks each backend {@code selection} names for a component against what {@code modules}
     * provide for it.
     *
     * @throws BackendNotPackagedException naming every setting the packaged modules cannot serve
     */
    public static void verify(BackendSelection selection, FactoryModules modules) {
        Map<String, Missing> missing = new LinkedHashMap<>();
        for (BackendChoice choice : selection.choices()) {
            for (String backend : choice.backends()) {
                if (!modules.provides(choice.component(), backend)) {
                    missing
                        .computeIfAbsent(choice.source() + "=" + backend,
                                key -> new Missing(choice.source(), backend, choice.component().many(), new ArrayList<>()))
                        .components()
                        .add(choice.component());
                }
            }
        }
        if (!missing.isEmpty()) {
            throw new BackendNotPackagedException(
                    missing.values().stream().map(each -> each.description(modules)).collect(Collectors.joining("\n")),
                    missing.values().stream().map(each -> each.action(modules)).collect(Collectors.joining("\n")));
        }
    }

    private record Missing(String setting, String backend, boolean listed, List<BackendComponent> components) {

        String description(FactoryModules modules) {
            String named = this.setting + (this.listed ? " lists '" : " is '") + this.backend + "'";
            Set<BackendComponent> offered = modules.components(this.backend);
            if (offered.isEmpty()) {
                String packaged = modules.names().isEmpty() ? "none" : String.join(", ", modules.names());
                return named + " but no packaged module provides it (packaged: " + packaged + ").";
            }
            return named + " but " + this.backend + " provides no " + join(ids(this.components), "or")
                    + "; it provides " + join(ids(offered), "and") + ".";
        }

        String action(FactoryModules modules) {
            String choose = this.listed ? "remove '" + this.backend + "' from " + this.setting
                    : "set " + this.setting + " to " + alternatives(modules);
            if (modules.components(this.backend).isEmpty()) {
                return "Build factory-app with -Dwith-" + MODULES.getOrDefault(this.backend, this.backend) + ", or "
                        + choose + ".";
            }
            return Character.toUpperCase(choose.charAt(0)) + choose.substring(1) + ".";
        }

        private String alternatives(FactoryModules modules) {
            Set<String> common = new LinkedHashSet<>(modules.backends(this.components.getFirst()));
            this.components.forEach(component -> common.retainAll(modules.backends(component)));
            return common.isEmpty() ? "a packaged backend" : join(common, "or");
        }

        private static List<String> ids(Collection<BackendComponent> components) {
            return components.stream().map(BackendComponent::id).toList();
        }

        private static String join(Collection<String> words, String conjunction) {
            List<String> list = List.copyOf(words);
            if (list.size() == 1) {
                return list.getFirst();
            }
            return String.join(", ", list.subList(0, list.size() - 1)) + " " + conjunction + " " + list.getLast();
        }
    }
}
