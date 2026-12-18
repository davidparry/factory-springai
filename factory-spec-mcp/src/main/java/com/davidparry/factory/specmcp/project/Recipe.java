package com.davidparry.factory.specmcp.project;

import java.util.List;
import java.util.Optional;

/**
 * One way to add a test framework to a unit, read from {@code project/recipes/<id>/recipe.json}: the BOMs it
 * imports, the dependencies it adds, the build tasks it switches on, and the files it writes from the
 * templates under {@code project/templates}. Versions were filled in from the factory's own build, so a
 * project set up here tests on the releases the factory does. {@code when} names an option that must be
 * true, and {@code unless} a framework or platform whose presence makes the entry unnecessary.
 */
public record Recipe(String id, String ecosystem, String summary, List<String> closes, List<Option> options,
        List<Artifact> imports, List<Artifact> dependencies, List<String> tasks, List<FileTemplate> files) {

    private static final String DIRECTORY = "/project/recipes/";

    private static final String TEMPLATES = "/project/templates/";

    public Recipe {
        closes = Lists.of(closes);
        options = Lists.of(options);
        imports = Lists.of(imports);
        dependencies = Lists.of(dependencies);
        tasks = Lists.of(tasks);
        files = Lists.of(files);
    }

    /** The recipe {@code id}, empty when the server has none by that name. */
    public static Optional<Recipe> load(String id) {
        String path = DIRECTORY + id + "/recipe.json";
        return Resources.exists(path) ? Optional.of(Resources.json(path, Recipe.class)) : Optional.empty();
    }

    /** The text of the template {@code name}. */
    public static String template(String name) {
        return Resources.text(TEMPLATES + name);
    }

    /** One option a caller may pass, and what it does. */
    public record Option(String name, String description) {
    }

    /** One dependency or BOM import: its coordinate, its version when it is not managed, and where it goes. */
    public record Artifact(String coordinate, String version, String scope, String configuration, String when,
            String unless) {

        /** The group id. */
        public String group() {
            return this.coordinate.substring(0, this.coordinate.indexOf(':'));
        }

        /** The artifact id. */
        public String artifact() {
            return this.coordinate.substring(this.coordinate.indexOf(':') + 1);
        }
    }

    /** One file the recipe writes: the template, where it goes, and how it meets a file already there. */
    public record FileTemplate(String template, String path, String when, String merge) {
    }
}
