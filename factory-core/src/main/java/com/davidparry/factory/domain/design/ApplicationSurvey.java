package com.davidparry.factory.domain.design;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What a run's application tree already declares, read from its build manifests before a model
 * writes a technical design. The text is what the input screen reads. {@link #present()} is the
 * sentence a technical design has to copy.
 */
public record ApplicationSurvey(String name, String language, String build, String toolchain, List<String> dependencies,
        List<String> entryPoints, String description) {

    public ApplicationSurvey {
        name = name == null ? "" : name;
        language = language == null ? "" : language;
        build = build == null ? "" : build;
        toolchain = toolchain == null ? "" : toolchain;
        dependencies = dependencies == null ? List.of() : List.copyOf(dependencies);
        entryPoints = entryPoints == null ? List.of() : List.copyOf(entryPoints);
        description = description == null ? "" : description;
    }

    /** The sentence the technical design copies: the build, the name, the language and what is declared. */
    public String present() {
        String version = this.toolchain.isBlank() ? "" : " " + this.toolchain;
        String depends = this.dependencies.isEmpty() ? "none" : String.join(", ", this.dependencies);
        String entries = this.entryPoints.isEmpty() ? "none" : String.join(", ", this.entryPoints);
        return this.build + " project " + this.name + ", " + this.language + version + ". Dependencies: " + depends
                + ". Entry points: " + entries + ".";
    }

    /** The survey as the screen and the prompt read it, including a manifest description when one was written. */
    public String text() {
        return this.description.isBlank() ? present() : present() + "\n" + this.description;
    }

    /** Names the survey already settled, compared without regard to letter case. */
    public boolean settled(String option) {
        if (option == null || option.isBlank()) {
            return false;
        }
        String wanted = option.strip().toLowerCase(Locale.ROOT);
        for (String name : names()) {
            if (name.equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    private List<String> names() {
        List<String> names = new ArrayList<>();
        add(names, this.name);
        add(names, this.language);
        add(names, this.build);
        add(names, this.toolchain);
        for (String dependency : this.dependencies) {
            add(names, dependency);
            int colon = dependency.lastIndexOf(':');
            if (colon >= 0 && colon < dependency.length() - 1) {
                add(names, dependency.substring(colon + 1));
            }
        }
        for (String entry : this.entryPoints) {
            add(names, entry);
            int dot = entry.lastIndexOf('.');
            if (dot >= 0 && dot < entry.length() - 1) {
                add(names, entry.substring(dot + 1));
            }
        }
        return names;
    }

    private static void add(List<String> names, String value) {
        if (value != null && !value.isBlank()) {
            names.add(value.strip().toLowerCase(Locale.ROOT));
        }
    }
}
