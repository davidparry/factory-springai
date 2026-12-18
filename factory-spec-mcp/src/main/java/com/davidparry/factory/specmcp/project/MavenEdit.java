package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Dependencies and BOM imports added to a {@code pom.xml} by inserting text: each new entry goes in as the
 * last child of its container, the container is created when the POM has none, and indentation and line
 * endings follow the file. Nothing already in the file moves or changes.
 */
final class MavenEdit {

    private static final String DEPENDENCIES = "project/dependencies";

    private static final String MANAGED = "project/dependencyManagement/dependencies";

    private static final String INDENT = "    ";

    private String text;

    private final String newline;

    private final String unit;

    /** An edit of {@code text}, a well-formed POM. */
    MavenEdit(String text) {
        this.text = text;
        this.newline = text.contains("\r\n") ? "\r\n" : "\n";
        this.unit = XmlOutline.of(text).children("project").stream().findFirst()
            .map(child -> leading(text.substring(text.lastIndexOf('\n', child.start()) + 1, child.start())))
            .filter(indent -> !indent.isEmpty()).orElse(INDENT);
    }

    /** The POM as edited so far. */
    String text() {
        return this.text;
    }

    /** Add the dependency {@code coordinate} with {@code scope}, versioned by {@code version} when it is not managed. */
    void dependency(String coordinate, String version, String scope) {
        add(DEPENDENCIES, entry(coordinate, version, null, scope));
    }

    /** Import the BOM {@code coordinate} at {@code version} into the dependency management. */
    void bom(String coordinate, String version) {
        add(MANAGED, entry(coordinate, version, "pom", "import"));
    }

    private List<String> entry(String coordinate, String version, String type, String scope) {
        int colon = coordinate.indexOf(':');
        List<String> lines = new ArrayList<>();
        lines.add("<dependency>");
        lines.add(this.unit + "<groupId>" + coordinate.substring(0, colon) + "</groupId>");
        lines.add(this.unit + "<artifactId>" + coordinate.substring(colon + 1) + "</artifactId>");
        Optional.ofNullable(version).ifPresent(found -> lines.add(this.unit + "<version>" + found + "</version>"));
        Optional.ofNullable(type).ifPresent(found -> lines.add(this.unit + "<type>" + found + "</type>"));
        Optional.ofNullable(scope).ifPresent(found -> lines.add(this.unit + "<scope>" + found + "</scope>"));
        lines.add("</dependency>");
        return lines;
    }

    private void add(String path, List<String> lines) {
        Optional<XmlOutline.Element> container = XmlOutline.of(this.text).find(path);
        if (container.isPresent()) {
            insert(container.get(), lines);
            return;
        }
        int cut = path.lastIndexOf('/');
        String name = path.substring(cut + 1);
        List<String> wrapped = new ArrayList<>();
        wrapped.add("<" + name + ">");
        lines.forEach(line -> wrapped.add(this.unit + line));
        wrapped.add("</" + name + ">");
        add(path.substring(0, cut), wrapped);
    }

    private void insert(XmlOutline.Element element, List<String> lines) {
        int lineStart = this.text.lastIndexOf('\n', element.start()) + 1;
        String indent = leading(this.text.substring(lineStart, element.start()));
        StringBuilder block = new StringBuilder();
        lines.forEach(line -> block.append(indent).append(this.unit).append(line).append(this.newline));
        if (element.selfClosing()) {
            splice(element.start(), element.end(), "<" + element.name() + ">" + this.newline + block + indent + "</"
                    + element.name() + ">");
            return;
        }
        int closeLine = this.text.lastIndexOf('\n', element.close()) + 1;
        if (closeLine > element.open() && this.text.substring(closeLine, element.close()).isBlank()) {
            splice(closeLine, closeLine, block.toString());
        }
        else {
            splice(element.close(), element.close(), this.newline + block + indent);
        }
    }

    private void splice(int from, int to, String insert) {
        this.text = this.text.substring(0, from) + insert + this.text.substring(to);
    }

    private static String leading(String prefix) {
        int at = 0;
        while (at < prefix.length() && (prefix.charAt(at) == ' ' || prefix.charAt(at) == '\t')) {
            at++;
        }
        return prefix.substring(0, at);
    }
}
