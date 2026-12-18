package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.w3c.dom.Element;

/**
 * One {@code pom.xml}: its parent, properties, dependencies, managed dependencies and modules. A module
 * reads the properties and dependencies of the build root's POM beneath its own, which is how a reactor
 * whose root is also the parent shares them.
 */
record MavenPom(String version, String packaging, Parent parent, Map<String, String> properties,
        List<Dependency> dependencies, List<Dependency> managed, List<String> modules) {

    private static final Pattern PROPERTY = Pattern.compile("\\$\\{([^}]+)}");

    /** The parent a POM names. */
    record Parent(String coordinate, String version) {
    }

    /** {@code text} as a POM, empty when it is not well-formed XML. */
    static Optional<MavenPom> parse(String text) {
        return Xml.parse(text).map(project -> {
            Parent parent = Xml.child(project, "parent")
                .map(element -> new Parent(Xml.text(element, "groupId") + ":" + Xml.text(element, "artifactId"),
                        Xml.text(element, "version")))
                .orElse(null);
            Map<String, String> properties = new LinkedHashMap<>();
            Xml.child(project, "properties").map(Xml::elements).orElse(List.of())
                .forEach(property -> properties.put(property.getTagName(), property.getTextContent().strip()));
            return new MavenPom(Xml.text(project, "version"), Xml.text(project, "packaging"), parent, properties,
                    dependencies(project, "dependencies/dependency"),
                    dependencies(project, "dependencyManagement/dependencies/dependency"),
                    Xml.at(project, "modules/module").stream().map(module -> module.getTextContent().strip()).toList());
        });
    }

    /** What the unit at {@code dir} declares, under the POM at {@code root} when that is another directory. */
    static Declared declared(ProjectTree tree, String dir, String root) {
        String file = ProjectTree.join(dir, "pom.xml");
        String text = tree.read(file).orElse("");
        Optional<MavenPom> unit = parse(text);
        if (unit.isEmpty()) {
            return new Declared(List.of(), List.of(), text, List.of(file), false, Map.of());
        }
        MavenPom pom = unit.get();
        List<String> files = new ArrayList<>(List.of(file));
        Map<String, String> properties = new LinkedHashMap<>();
        List<Dependency> inherited = new ArrayList<>();
        if (!root.equals(dir)) {
            String rootFile = ProjectTree.join(root, "pom.xml");
            files.add(rootFile);
            tree.read(rootFile).flatMap(MavenPom::parse).ifPresent(parent -> {
                properties.putAll(parent.properties());
                parent.platforms().forEach(platform -> inherited.add(new Dependency(platform.coordinate(),
                        platform.scope(), platform.version(), "inherited from " + rootFile)));
                inherited.addAll(parent.dependencies());
            });
        }
        properties.putAll(pom.properties());
        Optional.ofNullable(pom.version()).or(() -> Optional.ofNullable(pom.parent()).map(Parent::version))
            .ifPresent(version -> properties.putIfAbsent("project.version", version));
        String via = pom.parent() == null ? "managed by the build's dependency management"
                : "managed by " + pom.parent().coordinate() + " " + pom.parent().version();
        List<Dependency> declared = new ArrayList<>();
        pom.platforms().forEach(platform -> declared.add(resolved(platform, properties, null)));
        inherited.forEach(dependency -> declared.add(dependency.via() == null ? resolved(dependency, properties, via)
                : new Dependency(dependency.coordinate(), dependency.scope(),
                        resolve(dependency.version(), properties), dependency.via())));
        pom.dependencies().forEach(dependency -> declared.add(resolved(dependency, properties, via)));
        return new Declared(declared, pom.modules(), text, files, "pom".equals(pom.packaging()), properties);
    }

    /** The parent and the imported BOMs, which are what manage the versions of everything else. */
    List<Dependency> platforms() {
        List<Dependency> platforms = new ArrayList<>();
        if (this.parent != null) {
            platforms.add(new Dependency(this.parent.coordinate(), "parent", this.parent.version(), null));
        }
        this.managed.stream().filter(managed -> "import".equals(managed.scope())).forEach(platforms::add);
        return platforms;
    }

    /** {@code value} with each {@code ${name}} the properties hold put in; null stays null. */
    static String resolve(String value, Map<String, String> properties) {
        if (value == null) {
            return null;
        }
        Matcher matcher = PROPERTY.matcher(value);
        return matcher.replaceAll(found -> Matcher.quoteReplacement(properties.getOrDefault(found.group(1), found.group())));
    }

    private static Dependency resolved(Dependency dependency, Map<String, String> properties, String via) {
        String version = resolve(dependency.version(), properties);
        return new Dependency(dependency.coordinate(), dependency.scope(), version, version == null ? via : null);
    }

    private static List<Dependency> dependencies(Element project, String path) {
        return Xml.at(project, path).stream()
            .map(element -> new Dependency(Xml.text(element, "groupId") + ":" + Xml.text(element, "artifactId"),
                    Xml.text(element, "scope"), Xml.text(element, "version"), null))
            .toList();
    }
}
