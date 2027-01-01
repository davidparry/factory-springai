package com.davidparry.factory.domain.design;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Structured output of the design-components agent: each component names the requirement ids it
 * covers. The draft's own components are its first option, {@link #PRIMARY}; it may propose up to
 * {@link #ALTERNATIVES} others, from which code selects one.
 */
public record ComponentDraft(List<Component> components, String rationale,
        @JsonProperty(required = false) @JsonInclude(JsonInclude.Include.NON_EMPTY) List<Alternative> alternatives) {

    /** The id of the option the draft's own components make. */
    public static final String PRIMARY = "primary";

    /** The most other options a draft proposes, three options in all. */
    public static final int ALTERNATIVES = 2;

    public ComponentDraft {
        components = components == null ? List.of() : List.copyOf(components);
        rationale = rationale == null ? "" : rationale;
        alternatives = Objects.requireNonNullElse(alternatives, List.<Alternative>of()).stream()
                .limit(ALTERNATIVES).toList();
    }

    public ComponentDraft(List<Component> components, String rationale) {
        this(components, rationale, List.of());
    }

    /** Every option, the draft's own first. */
    public List<Alternative> options() {
        List<Alternative> all = new ArrayList<>(List.of(new Alternative(PRIMARY, this.components, this.rationale)));
        all.addAll(this.alternatives);
        return List.copyOf(all);
    }

    /** The draft of option {@code id} alone; this draft's own components when no alternative has that id. */
    public ComponentDraft chosen(String id) {
        return this.alternatives.stream().filter(option -> option.id().equals(id)).findFirst()
                .map(Alternative::draft).orElseGet(() -> new ComponentDraft(this.components, this.rationale));
    }

    /** Every option as the reviewers that score them read it. */
    public String compared(String requirements) {
        StringBuilder text = new StringBuilder(requirements.strip()).append('\n');
        for (Alternative option : options()) {
            text.append('\n');
            DesignTables.components(text, "Option " + option.id(), option.draft());
        }
        return text.toString();
    }

    /** One other way to divide the work. */
    public record Alternative(String id, List<Component> components, String rationale) {

        public Alternative {
            id = Objects.requireNonNullElse(id, "").strip();
            components = List.copyOf(Objects.requireNonNullElse(components, List.of()));
            rationale = Objects.requireNonNullElse(rationale, "");
        }

        public ComponentDraft draft() {
            return new ComponentDraft(this.components, this.rationale);
        }
    }

    /** The component names, in draft order. */
    public List<String> names() {
        return this.components.stream().map(Component::name).toList();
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
