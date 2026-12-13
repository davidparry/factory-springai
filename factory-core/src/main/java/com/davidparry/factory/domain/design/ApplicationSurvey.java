package com.davidparry.factory.domain.design;

import java.util.List;
import java.util.Locale;

/**
 * What a tree already declares, read from its build files. The technical design copies this and
 * may leave a choice open only when the tree does not already settle it.
 */
public record ApplicationSurvey(String name, String language, String build, String toolchain,
        List<String> dependencies, List<String> entryPoints, boolean recognized) {

    public ApplicationSurvey {
        name = name == null ? "" : name;
        language = language == null ? "" : language;
        build = build == null ? "" : build;
        toolchain = toolchain == null ? "" : toolchain;
        dependencies = dependencies == null ? List.of() : List.copyOf(dependencies);
        entryPoints = entryPoints == null ? List.of() : List.copyOf(entryPoints);
    }

    /** The text the design model and the input screen read. */
    public String text() {
        StringBuilder text = new StringBuilder();
        text.append("Application survey\n");
        text.append("Name: ").append(this.name).append('\n');
        text.append("Language: ").append(this.language).append('\n');
        text.append("Build: ").append(this.build).append('\n');
        text.append("Toolchain: ").append(this.toolchain).append('\n');
        text.append("Dependencies: ").append(this.dependencies.isEmpty() ? "none"
                : String.join(", ", this.dependencies)).append('\n');
        text.append("Entry points: ").append(this.entryPoints.isEmpty() ? "none"
                : String.join(", ", this.entryPoints)).append('\n');
        return text.toString();
    }

    /**
     * Whether {@code question} is already answered by this tree, or either option is a name the
     * tree already declares. A Spring Boot parent settles the web stack. A language, a build, or a
     * declared dependency is not left open.
     */
    public boolean settles(String question, String first, String second) {
        String asked = lower(question);
        String declared = text().toLowerCase(Locale.ROOT);
        if (contains(declared, first) || contains(declared, second)) {
            return true;
        }
        if (asked.contains("language") && !this.language.isBlank()) {
            return true;
        }
        if ((asked.contains("build") || asked.contains("maven") || asked.contains("gradle"))
                && !this.build.isBlank()) {
            return true;
        }
        boolean boot = declared.contains("spring-boot");
        return boot && (asked.contains("web server") || asked.contains("http server")
                || asked.contains("servlet"));
    }

    private static boolean contains(String declared, String option) {
        String value = lower(option);
        return value.length() > 2 && declared.contains(value);
    }

    private static String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
