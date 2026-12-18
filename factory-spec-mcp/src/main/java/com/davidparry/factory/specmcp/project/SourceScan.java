package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One pass over a unit's sources, each file read once: the languages they are written in, the types and
 * packages they declare, the first source each searched-for text appears in, and the first value each
 * capture pattern finds. A type is its package and file name where the language declares packages, else
 * the file's path.
 */
final class SourceScan {

    static final int TYPES = 40;

    /** Where a searched-for text was first found: the source's path and the type it declares. */
    record Hit(String path, String type, boolean production) {
    }

    private final ProjectTree tree;

    private final Map<String, String> extensions;

    private final Pattern packageDeclaration;

    private final Collection<String> literals;

    private final List<Pattern> captures;

    private final Map<String, Integer> languages = new LinkedHashMap<>();

    private final Map<String, Hit> hits = new LinkedHashMap<>();

    private final Map<String, String> captured = new LinkedHashMap<>();

    private final List<String> productionTypes = new ArrayList<>();

    private final List<String> testTypes = new ArrayList<>();

    private final List<String> packages = new ArrayList<>();

    private int productionFiles;

    private int testFiles;

    SourceScan(ProjectTree tree, Map<String, String> extensions, String packageDeclaration, Collection<String> literals,
            Collection<String> captures) {
        this.tree = tree;
        this.extensions = extensions;
        this.packageDeclaration = packageDeclaration == null ? null
                : Pattern.compile(packageDeclaration, Pattern.MULTILINE);
        this.literals = literals;
        this.captures = captures.stream().map(Pattern::compile).toList();
    }

    /** Read every file in {@code files}, the production sources when {@code production}. */
    SourceScan scan(List<String> files, boolean production) {
        files.forEach(file -> read(file, production));
        return this;
    }

    /** Read one more file that is not a source, such as a properties file, for its captures alone. */
    SourceScan captureFile(String file) {
        this.tree.read(file).ifPresent(this::captureText);
        return this;
    }

    /** The languages found, the most used first. */
    List<String> languages() {
        return this.languages.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
            .map(Map.Entry::getKey).toList();
    }

    /** Where {@code literal} was first found. */
    Optional<Hit> hit(String literal) {
        return Optional.ofNullable(this.hits.get(literal));
    }

    /** The first group {@code pattern} first matched. */
    Optional<String> captured(String pattern) {
        return Optional.ofNullable(this.captured.get(pattern));
    }

    /** The first {@value #TYPES} production types, in path order. */
    List<String> productionTypes() {
        return this.productionTypes;
    }

    /** The first {@value #TYPES} test types, in path order. */
    List<String> testTypes() {
        return this.testTypes;
    }

    /** How many production sources were read. */
    int productionFiles() {
        return this.productionFiles;
    }

    /** How many test sources were read. */
    int testFiles() {
        return this.testFiles;
    }

    /** The longest package every production source sits in, or empty when they share none. */
    Optional<String> commonPackage() {
        if (this.packages.isEmpty()) {
            return Optional.empty();
        }
        String[] common = this.packages.getFirst().split("\\.");
        int length = common.length;
        for (String name : this.packages) {
            String[] parts = name.split("\\.");
            int same = 0;
            while (same < Math.min(length, parts.length) && parts[same].equals(common[same])) {
                same++;
            }
            length = same;
        }
        return length == 0 ? Optional.empty() : Optional.of(String.join(".", List.of(common).subList(0, length)));
    }

    private void read(String file, boolean production) {
        this.extensions.entrySet().stream().filter(entry -> file.endsWith(entry.getKey())).findFirst()
            .ifPresent(entry -> this.languages.merge(entry.getValue(), 1, Integer::sum));
        String text = this.tree.read(file).orElse("");
        String declared = declaredPackage(text);
        String type = declared == null ? file : declared + "." + simpleName(file);
        List<String> types;
        if (production) {
            types = this.productionTypes;
            this.productionFiles++;
        }
        else {
            types = this.testTypes;
            this.testFiles++;
        }
        if (types.size() < TYPES) {
            types.add(type);
        }
        if (production && declared != null) {
            this.packages.add(declared);
        }
        for (String literal : this.literals) {
            if (!this.hits.containsKey(literal) && text.contains(literal)) {
                this.hits.put(literal, new Hit(file, type, production));
            }
        }
        captureText(text);
    }

    private void captureText(String text) {
        for (Pattern pattern : this.captures) {
            Matcher matcher = pattern.matcher(text);
            if (!this.captured.containsKey(pattern.pattern()) && matcher.find()) {
                this.captured.put(pattern.pattern(), matcher.group(1));
            }
        }
    }

    private String declaredPackage(String text) {
        if (this.packageDeclaration == null) {
            return null;
        }
        Matcher matcher = this.packageDeclaration.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String simpleName(String file) {
        String name = file.substring(file.lastIndexOf('/') + 1);
        return name.substring(0, name.lastIndexOf('.'));
    }
}
