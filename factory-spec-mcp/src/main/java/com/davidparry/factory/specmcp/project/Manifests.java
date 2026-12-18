package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.specmcp.project.Signatures.Ecosystem;
import com.davidparry.factory.specmcp.project.Signatures.Manifest;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * What a unit declares, read the way its ecosystem's manifest format says: a POM, a Gradle build, a
 * {@code package.json}, or files matched by name whose patterns each name one dependency.
 */
final class Manifests {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private Manifests() {
    }

    /** What the unit of {@code ecosystem} at {@code dir} declares, in the build rooted at {@code root}. */
    static Declared declared(ProjectTree tree, Ecosystem ecosystem, String dir, String root) {
        Manifest manifest = ecosystem.manifest();
        return switch (manifest.format()) {
            case "maven-pom" -> MavenPom.declared(tree, dir, root);
            case "gradle" -> GradleBuild.declared(tree, dir, root, manifest.catalog());
            case "package-json" -> packageJson(tree, dir, manifest.sections());
            default -> patterns(tree, dir, manifest);
        };
    }

    private static Declared packageJson(ProjectTree tree, String dir, List<String> sections) {
        String file = ProjectTree.join(dir, "package.json");
        String text = tree.read(file).orElse("");
        JsonNode json = json(text);
        List<Dependency> dependencies = new ArrayList<>();
        sections.forEach(section -> json.path(section).propertyStream()
            .forEach(entry -> dependencies.add(new Dependency(entry.getKey(), section,
                    entry.getValue().isString() ? entry.getValue().stringValue() : null, null))));
        JsonNode workspaces = json.path("workspaces");
        List<String> modules = (workspaces.isArray() ? workspaces : workspaces.path("packages")).valueStream()
            .filter(JsonNode::isString).map(JsonNode::stringValue).toList();
        return new Declared(dependencies, modules, text, List.of(file), false, Map.of());
    }

    private static Declared patterns(ProjectTree tree, String dir, Manifest manifest) {
        List<String> files = tree.files(dir).stream()
            .filter(name -> manifest.files().stream().anyMatch(glob -> ProjectTree.matches(glob, name)))
            .map(name -> ProjectTree.join(dir, name)).toList();
        List<Pattern> patterns = manifest.patterns().stream().map(pattern -> Pattern.compile(pattern, Pattern.MULTILINE))
            .toList();
        StringBuilder text = new StringBuilder();
        Set<String> names = new LinkedHashSet<>();
        for (String file : files) {
            String content = tree.read(file).orElse("");
            text.append(content).append('\n');
            for (Pattern pattern : patterns) {
                Matcher matcher = pattern.matcher(content);
                while (matcher.find()) {
                    names.add(matcher.group(1));
                }
            }
        }
        List<Dependency> dependencies = names.stream().map(name -> new Dependency(name, null, null, null)).toList();
        return new Declared(dependencies, List.of(), text.toString(), files, false, Map.of());
    }

    private static JsonNode json(String text) {
        try {
            return JSON.readTree(text);
        }
        catch (JacksonException ex) {
            return JSON.createObjectNode();
        }
    }
}
