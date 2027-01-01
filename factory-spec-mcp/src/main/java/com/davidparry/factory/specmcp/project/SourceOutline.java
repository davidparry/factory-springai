package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What {@code source_outline} reports for one unit: the conventions for its languages and for the frameworks
 * found in it, then an outline of each source file under its production and test roots. A Java file is
 * read by {@link JavaOutline}; a file in another language gives the lines its language's declaration patterns
 * match. Packages and types narrow the files outlined, and the reply stops at a size limit and says how many
 * files it left out. Nothing here writes a file.
 */
public final class SourceOutline {

    /** About how many characters of outline one reply holds. */
    static final int LIMIT = 48 * 1024;

    /** The longest source line a declaration is shown with. */
    static final int LINE = 160;

    private final ProjectTree tree;

    private final Architecture architecture;

    private final int limit;

    /** The outlines of the project at {@code root}, a real path. */
    public SourceOutline(Path root) {
        this(root, Architecture.load(), LIMIT);
    }

    SourceOutline(Path root, Architecture architecture, int limit) {
        this.tree = new ProjectTree(root, ProjectTree.Limits.DEFAULT);
        this.architecture = architecture;
        this.limit = limit;
    }

    /**
     * The conventions for {@code unit} and the outline of each of its source files, only those in one of
     * {@code packages} or declaring one of {@code types} when either is given.
     */
    public Map<String, Object> outline(Unit unit, List<String> packages, List<String> types) {
        Map<String, List<String>> conventions = new LinkedHashMap<>();
        unit.code().languages().forEach(language -> this.architecture.language(language)
            .ifPresent(found -> conventions.put(language, found.conventions())));
        unit.frameworks().forEach(found -> this.architecture.framework(found.id())
            .ifPresent(framework -> conventions.put(found.id(), framework.conventions())));
        if (!this.architecture.forbidden().isEmpty()) {
            conventions.put("dependencies", this.architecture.forbidden());
        }
        Set<String> roots = new LinkedHashSet<>(unit.paths().production());
        roots.addAll(unit.paths().tests());
        List<Map<String, Object>> files = new ArrayList<>();
        int size = 0;
        int omitted = 0;
        for (String root : roots) {
            for (String path : this.tree.sources(root, unit.ecosystem().extensions().keySet())) {
                SourceFile file = file(unit, path);
                if (file.wanted(packages, types)) {
                    int cost = file.tree().toString().length();
                    if (omitted == 0 && size + cost <= this.limit) {
                        files.add(file.tree());
                        size += cost;
                    }
                    else {
                        omitted++;
                    }
                }
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        body.put("conventions", conventions);
        body.put("files", files);
        body.put("omitted", omitted);
        body.put("nextStep", omitted == 0
                ? "Call source_read with a file's path and a line range to read a declaration in full."
                : omitted + " more files match, left out to keep the reply small; call source_outline again with "
                        + "fewer packages or types to outline them, or source_read to read one.");
        return body;
    }

    private SourceFile file(Unit unit, String path) {
        String language = unit.ecosystem().extensions().entrySet().stream()
            .filter(extension -> path.endsWith(extension.getKey())).map(Map.Entry::getValue).findFirst().orElse("");
        String text = this.tree.read(path).orElse("");
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("path", path);
        tree.put("language", language);
        List<String> names = new ArrayList<>();
        if (language.equals("java")) {
            JavaOutline outline = JavaOutline.of(text);
            outline.types().forEach(type -> names.add(type.name()));
            tree.put("types", outline.types().stream().map(type -> type.tree(outline.pkg())).toList());
        }
        else {
            Lines lines = Lines.of(text);
            Map<Integer, String> found = new TreeMap<>();
            this.architecture.language(language).map(Architecture.Language::declarations).orElse(List.of())
                .forEach(declaration -> {
                    Matcher matcher = Pattern.compile(declaration.pattern(), Pattern.MULTILINE).matcher(text);
                    while (matcher.find()) {
                        if (matcher.group(1) != null) {
                            int line = lines.at(matcher.start(1));
                            found.put(line, line + ": " + clip(lines.text(line)));
                            names.add(matcher.group(1));
                        }
                    }
                });
            tree.put("declarations", List.copyOf(found.values()));
        }
        return new SourceFile(path, names, tree);
    }

    private static String clip(String line) {
        String shown = line.stripTrailing();
        return shown.length() <= LINE ? shown : shown.substring(0, LINE - 1) + "…";
    }

    /** One source file: its path, the names it declares, and its outline. */
    private record SourceFile(String path, List<String> names, Map<String, Object> tree) {

        /**
         * Whether the file is outlined: always when neither packages nor types are named, else when it sits in
         * one of the packages or their subpackages, a package standing for the directories it names, or
         * declares a type with the simple name of one of the types.
         */
        boolean wanted(List<String> packages, List<String> types) {
            return packages.isEmpty() && types.isEmpty()
                    || packages.stream().anyMatch(name -> ("/" + this.path).contains("/" + name.replace('.', '/') + "/"))
                    || types.stream().anyMatch(name -> this.names.contains(name.substring(name.lastIndexOf('.') + 1)));
        }
    }
}
