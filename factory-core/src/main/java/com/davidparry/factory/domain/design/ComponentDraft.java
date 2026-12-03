package com.davidparry.factory.domain.design;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Structured output of the design-components agent: each component names the requirement ids it
 * covers. A draft whose components cite nothing, or cite an id the requirements do not hold, is
 * refused, and the model is told why.
 */
@CitesRequirements
public record ComponentDraft(List<Component> components, String rationale) {

    public ComponentDraft {
        components = components == null ? List.of() : List.copyOf(components);
        rationale = rationale == null ? "" : rationale;
    }

    /** The component names, in draft order. */
    public List<String> names() {
        return this.components.stream().map(Component::name).toList();
    }

    /** Every requirement id a component cites, in draft order. */
    public Set<String> cited() {
        Set<String> ids = new LinkedHashSet<>();
        this.components.forEach(component -> ids.addAll(component.requirementIds()));
        return ids;
    }

    /** A draft whose components are named and each cite {@code AC-1}. */
    public static ComponentDraft named(String rationale, String... names) {
        List<Component> components = new ArrayList<>();
        for (String name : names) {
            String id = name.toLowerCase(Locale.ROOT).replace(' ', '-');
            components.add(new Component(id, name, name, List.of("AC-1")));
        }
        return new ComponentDraft(components, rationale);
    }

    /**
     * One component: its id, name and responsibility, and the acceptance-criterion ids, such as
     * {@code AC-1}, it exists to satisfy. The id and name are required.
     */
    public record Component(String id, String name, String responsibility, List<String> requirementIds) {

        public Component {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("A component needs an id");
            }
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("A component needs a name");
            }
            responsibility = responsibility == null ? "" : responsibility;
            requirementIds = requirementIds == null ? List.of() : List.copyOf(requirementIds);
        }
    }
}
