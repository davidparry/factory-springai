package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A Gradle build read as text, since evaluating a script would mean running the build: the dependencies a
 * script declares in string, map and version-catalog notation, and the projects its settings include. A
 * catalog alias resolves through the build root's version catalog, a bundle to every library it names. A
 * module also reads the dependencies the root script declares, which is how {@code subprojects} shares them.
 */
final class GradleBuild {

    private static final String CONFIGURATION =
            "\\b([a-z][A-Za-z0-9]*)\\s*\\(?\\s*(?:(?:enforcedPlatform|platform)\\s*\\(\\s*)?";

    private static final Pattern STRING = Pattern.compile(CONFIGURATION
            + "[\"']([A-Za-z0-9_.\\-]+:[A-Za-z0-9_.\\-]+)(?::([^\"':@]+))?[^\"']*[\"']");

    private static final Pattern MAP = Pattern.compile(CONFIGURATION
            + "group\\s*[:=]\\s*[\"']([^\"']+)[\"']\\s*,\\s*name\\s*[:=]\\s*[\"']([^\"']+)[\"']"
            + "(?:\\s*,\\s*version\\s*[:=]\\s*[\"']([^\"']+)[\"'])?");

    private static final Pattern ALIAS = Pattern.compile(CONFIGURATION + "libs\\.([A-Za-z0-9_.]+)");

    private static final Pattern INCLUDE = Pattern.compile("^\\s*include\\b(.*)$", Pattern.MULTILINE);

    private static final Pattern QUOTED = Pattern.compile("[\"']([^\"']+)[\"']");

    private static final Pattern HEADER = Pattern.compile("^\\[([A-Za-z0-9_.\\-]+)]$");

    private static final Pattern ENTRY = Pattern.compile("^([A-Za-z0-9_.\\-]+)\\s*=\\s*(.+)$");

    private static final Pattern PLAIN = Pattern.compile("^\"([^\":]+:[^\":]+)(?::([^\"]+))?\"");

    private static final Pattern MODULE = Pattern.compile("module\\s*=\\s*\"([^\"]+)\"");

    private static final Pattern GROUP = Pattern.compile("group\\s*=\\s*\"([^\"]+)\"");

    private static final Pattern NAME = Pattern.compile("name\\s*=\\s*\"([^\"]+)\"");

    private static final Pattern VERSION = Pattern.compile("version\\s*=\\s*\"([^\"]+)\"");

    private static final Pattern VERSION_REF = Pattern.compile("version\\.ref\\s*=\\s*\"([^\"]+)\"");

    private static final String VIA = "version from the build's platform";

    private GradleBuild() {
    }

    /** A build's version catalog: its libraries and bundles by normalized alias. */
    record Catalog(Map<String, Dependency> libraries, Map<String, List<String>> bundles) {
    }

    /** The build script in {@code dir}: {@code build.gradle.kts} when there is one, else {@code build.gradle}. */
    static String script(ProjectTree tree, String dir) {
        String kotlin = ProjectTree.join(dir, "build.gradle.kts");
        return tree.isFile(kotlin) ? kotlin : ProjectTree.join(dir, "build.gradle");
    }

    /** The settings file at the build root {@code root}, Kotlin first; it may not exist. */
    static String settings(ProjectTree tree, String root) {
        String kotlin = ProjectTree.join(root, "settings.gradle.kts");
        return tree.isFile(kotlin) ? kotlin : ProjectTree.join(root, "settings.gradle");
    }

    /** What the unit at {@code dir} declares, in the build rooted at {@code root} with its catalog at {@code catalog}. */
    static Declared declared(ProjectTree tree, String dir, String root, String catalog) {
        String file = script(tree, dir);
        String text = tree.read(file).orElse("");
        List<String> files = new ArrayList<>(List.of(file));
        StringBuilder evidence = new StringBuilder(text);
        String catalogFile = ProjectTree.join(root, catalog);
        Optional<String> toml = tree.read(catalogFile);
        toml.ifPresent(found -> {
            files.add(catalogFile);
            evidence.append('\n').append(found);
        });
        Catalog aliases = catalog(toml.orElse(""));
        List<Dependency> dependencies = new ArrayList<>();
        List<String> modules = List.of();
        if (root.equals(dir)) {
            String settings = settings(tree, root);
            Optional<String> included = tree.read(settings);
            included.ifPresent(found -> files.add(settings));
            modules = includes(included.orElse(""));
        }
        else {
            String rootFile = script(tree, root);
            String rootText = tree.read(rootFile).orElse("");
            files.add(rootFile);
            evidence.append('\n').append(rootText);
            dependencies.addAll(dependencies(rootText, aliases));
        }
        dependencies.addAll(dependencies(text, aliases));
        boolean aggregator = !modules.isEmpty() && !tree.isDirectory(ProjectTree.join(dir, "src"));
        return new Declared(dependencies, modules, evidence.toString(), files, aggregator, Map.of());
    }

    /** The dependencies {@code script} declares, catalog aliases resolved through {@code catalog}. */
    static List<Dependency> dependencies(String script, Catalog catalog) {
        List<Dependency> found = new ArrayList<>();
        Matcher string = STRING.matcher(script);
        while (string.find()) {
            found.add(declared(string.group(1), string.group(2), string.group(3)));
        }
        Matcher map = MAP.matcher(script);
        while (map.find()) {
            found.add(declared(map.group(1), map.group(2) + ":" + map.group(3), map.group(4)));
        }
        Matcher alias = ALIAS.matcher(script);
        while (alias.find()) {
            String configuration = alias.group(1);
            String name = alias.group(2).replaceFirst("\\.get$", "");
            List<String> libraries = name.startsWith("bundles.")
                    ? catalog.bundles().getOrDefault(name.substring("bundles.".length()), List.of()) : List.of(name);
            libraries.stream().map(catalog.libraries()::get).filter(library -> library != null)
                .forEach(library -> found.add(declared(configuration, library.coordinate(), library.version())));
        }
        return found;
    }

    /** The project directories {@code settings} includes: {@code ':app:core'} is {@code app/core}. */
    static List<String> includes(String settings) {
        List<String> modules = new ArrayList<>();
        Matcher include = INCLUDE.matcher(settings);
        while (include.find()) {
            Matcher name = QUOTED.matcher(include.group(1));
            while (name.find()) {
                modules.add(name.group(1).replaceFirst("^:", "").replace(':', '/'));
            }
        }
        return modules;
    }

    /** The libraries and bundles of a version catalog; a section it does not use is ignored. */
    static Catalog catalog(String toml) {
        Map<String, String> versions = new LinkedHashMap<>();
        Map<String, String> libraries = new LinkedHashMap<>();
        Map<String, List<String>> bundles = new LinkedHashMap<>();
        String section = "";
        for (String line : toml.split("\n")) {
            String entry = line.strip();
            Matcher header = HEADER.matcher(entry);
            Matcher pair = ENTRY.matcher(entry);
            if (header.matches()) {
                section = header.group(1);
            }
            else if (pair.matches()) {
                String key = pair.group(1);
                String value = pair.group(2);
                switch (section) {
                    case "versions" -> versions.put(key, value.replace("\"", "").strip());
                    case "libraries" -> libraries.put(alias(key), value);
                    case "bundles" -> bundles.put(alias(key), quoted(value).stream().map(GradleBuild::alias).toList());
                    default -> {
                    }
                }
            }
        }
        Map<String, Dependency> resolved = new LinkedHashMap<>();
        libraries.forEach((key, value) -> resolved.put(key, library(value, versions)));
        return new Catalog(resolved, bundles);
    }

    private static Dependency library(String value, Map<String, String> versions) {
        Matcher plain = PLAIN.matcher(value);
        if (plain.find()) {
            return new Dependency(plain.group(1), null, plain.group(2), null);
        }
        String coordinate = find(MODULE, value)
            .orElseGet(() -> find(GROUP, value).orElse("") + ":" + find(NAME, value).orElse(""));
        String version = find(VERSION, value).or(() -> find(VERSION_REF, value).map(versions::get)).orElse(null);
        return new Dependency(coordinate, null, version, null);
    }

    private static Dependency declared(String configuration, String coordinate, String version) {
        return new Dependency(coordinate, configuration, version, version == null ? VIA : null);
    }

    private static Optional<String> find(Pattern pattern, String value) {
        Matcher matcher = pattern.matcher(value);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }

    private static List<String> quoted(String value) {
        List<String> found = new ArrayList<>();
        Matcher matcher = QUOTED.matcher(value);
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        return found;
    }

    private static String alias(String key) {
        return key.replace('-', '.').replace('_', '.');
    }
}
