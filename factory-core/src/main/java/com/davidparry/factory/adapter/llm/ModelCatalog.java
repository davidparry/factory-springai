package com.davidparry.factory.adapter.llm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.davidparry.factory.domain.agent.ModelRole;

/**
 * The models configuration names: each role's model and its fallbacks, and single agents' overrides.
 * An agent's candidates, in the order they are tried, are its own model when it has one, then its
 * role's model, then the role's fallbacks; a fallback runs with the agent's sampling keys.
 */
public final class ModelCatalog {

    private final Map<ModelRole, Role> roles;

    private final Map<String, ModelSettings> agents;

    public ModelCatalog(Map<ModelRole, Role> roles, Map<String, ModelSettings> agents) {
        this.roles = Map.copyOf(roles);
        this.agents = Map.copyOf(agents);
        for (ModelRole role : ModelRole.values()) {
            if (!this.roles.containsKey(role)) {
                throw new IllegalStateException("No model configured for role %s; set factory.models.%s"
                        .formatted(role, role.name().toLowerCase(Locale.ROOT)));
            }
        }
    }

    /** The agents with an override, by id. */
    public Set<String> overriddenAgents() {
        return this.agents.keySet();
    }

    /** {@code role}'s model and fallbacks. */
    public Role role(ModelRole role) {
        return this.roles.get(role);
    }

    /** The models agent {@code agent} on {@code role} tries, in order, each complete. */
    public List<ModelSettings> candidates(String agent, ModelRole role) {
        Role configured = role(role);
        Optional<ModelSettings> own = Optional.ofNullable(agent == null ? null : this.agents.get(agent));
        ModelSettings first = own.map(settings -> settings.over(configured.primary())).orElse(configured.primary());
        Map<String, ModelSettings> ordered = new LinkedHashMap<>();
        ordered.put(key(first), first.requireComplete("factory.models.agents.[%s]".formatted(agent)));
        ModelSettings sampling = first;
        if (own.isPresent()) {
            ordered.putIfAbsent(key(configured.primary()), configured.primary().sampledAs(sampling));
        }
        for (ModelSettings fallback : configured.fallbacks()) {
            ordered.putIfAbsent(key(fallback), fallback.sampledAs(sampling));
        }
        return List.copyOf(ordered.values());
    }

    /** Every model this catalog can call, for the checks at startup. */
    public List<ModelSettings> all() {
        List<ModelSettings> all = new ArrayList<>();
        for (Map.Entry<ModelRole, Role> entry : this.roles.entrySet()) {
            all.add(entry.getValue().primary());
            all.addAll(entry.getValue().fallbacks());
        }
        this.agents.forEach((agent, settings) -> {
            for (ModelRole role : ModelRole.values()) {
                all.add(settings.over(role(role).primary()));
            }
        });
        return List.copyOf(all);
    }

    private static String key(ModelSettings settings) {
        return settings.provider() + "|" + settings.model();
    }

    /** A role's model and the fallbacks tried after it. */
    public record Role(ModelSettings primary, List<ModelSettings> fallbacks) {

        public Role {
            Objects.requireNonNull(primary, "primary");
            fallbacks = fallbacks == null ? List.of() : List.copyOf(fallbacks);
            for (ModelSettings fallback : fallbacks) {
                if (fallback.samples()) {
                    throw new IllegalStateException("A fallback runs with its agent's sampling keys, so %s may set "
                            .formatted(fallback.model()) + "only model keys");
                }
            }
        }
    }
}
