package com.davidparry.factory.backend;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;

/**
 * The backend each component uses, read from configuration in the order {@link BackendComponent}
 * describes. Conditions, the startup check, the auto-configuration filter and
 * {@code /actuator/info} all read it, so they cannot disagree about a setting.
 */
public final class BackendSelection {

    private final Map<BackendComponent, BackendChoice> choices;

    private BackendSelection(Map<BackendComponent, BackendChoice> choices) {
        this.choices = choices;
    }

    public static BackendSelection from(Environment environment) {
        Binder binder = Binder.get(Objects.requireNonNull(environment, "environment"));
        Map<BackendComponent, BackendChoice> choices = new EnumMap<>(BackendComponent.class);
        for (BackendComponent component : BackendComponent.values()) {
            choices.put(component, component.many() ? list(binder, component) : single(binder, component));
        }
        return new BackendSelection(choices);
    }

    public BackendChoice choice(BackendComponent component) {
        return this.choices.get(Objects.requireNonNull(component, "component"));
    }

    /** Every component's choice, in {@link BackendComponent} order. */
    public List<BackendChoice> choices() {
        return List.copyOf(this.choices.values());
    }

    /** Every backend some component uses. */
    public Set<String> inUse() {
        Set<String> backends = new LinkedHashSet<>();
        this.choices.values().forEach(choice -> backends.addAll(choice.backends()));
        return backends;
    }

    static String normalize(String backend) {
        return backend.trim().toLowerCase(Locale.ROOT);
    }

    private static BackendChoice single(Binder binder, BackendComponent component) {
        for (String key : component.keys()) {
            String backend = binder.bind(key, String.class).map(BackendSelection::normalize).orElse("");
            if (!backend.isEmpty()) {
                return new BackendChoice(component, List.of(backend), key);
            }
        }
        return new BackendChoice(component, List.of(component.fallback()), BackendChoice.DEFAULT);
    }

    private static BackendChoice list(Binder binder, BackendComponent component) {
        String key = component.keys().getFirst();
        List<String> backends = binder.bind(key, Bindable.listOf(String.class))
            .orElse(List.of())
            .stream()
            .map(BackendSelection::normalize)
            .filter(name -> !name.isEmpty())
            .distinct()
            .toList();
        return new BackendChoice(component, backends, backends.isEmpty() ? BackendChoice.DEFAULT : key);
    }
}
