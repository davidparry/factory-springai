package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.memory.TextDigest;

/**
 * How a checkout becomes areas, and how those areas are hashed. The model never sees the tree.
 * An area is one build module when the repository has several, otherwise one top-level source
 * root when it has several, otherwise the repository. An area whose excerpt would not fit the
 * tool-result cap is split at the next directory. The source fingerprint is the SHA-256 of the
 * commit and the sorted area hashes. The understanding hash is the SHA-256 of the narrative and
 * every stored area brief, in area-id order.
 */
public final class ArchitectureLayout {

    /**
     * Characters of an excerpt that still fit a tool result. The factory caps a tool result at
     * 1000 tokens, and a token is counted as about four characters.
     */
    public static final int EXCERPT_LIMIT = 4_000;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final Pattern MAVEN_MODULE = Pattern.compile("<module>\\s*([^<]+?)\\s*</module>");

    private static final Pattern GRADLE_INCLUDE = Pattern.compile("include\\s*\\(?([^\\n]*)");

    private static final Pattern QUOTED = Pattern.compile("['\"]([^'\"]+)['\"]");

    private static final Pattern JAVA_TYPE = Pattern.compile(
            "(?m)^\\s*(?:public\\s+)?(?:final\\s+|sealed\\s+|abstract\\s+|open\\s+)*(?:class|interface|enum|record)\\s+([A-Za-z_][A-Za-z0-9_]*)");

    private static final Pattern TYPESCRIPT_TYPE = Pattern.compile(
            "(?m)^\\s*export\\s+(?:default\\s+)?(?:abstract\\s+)?(?:class|interface|type|function|enum)\\s+([A-Za-z_][A-Za-z0-9_]*)");

    private static final Pattern GO_TYPE = Pattern.compile("(?m)^\\s*type\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+");

    private static final Set<String> SOURCE_ROOTS = Set.of("src", "app", "services", "packages", "cmd", "internal",
            "lib", "modules", "apps");

    private ArchitectureLayout() {
    }

    /**
     * The public type declared in the opening lines of {@code path}, or empty when none is, or
     * the file is not a source the layout reads types from.
     */
    public static String typeName(String path, String head) {
        if (path == null || head == null || head.isBlank()) {
            return "";
        }
        String lower = path.toLowerCase(Locale.ROOT);
        Pattern pattern = lower.endsWith(".java") || lower.endsWith(".kt") ? JAVA_TYPE
                : lower.endsWith(".ts") || lower.endsWith(".tsx") ? TYPESCRIPT_TYPE
                        : lower.endsWith(".go") ? GO_TYPE : null;
        if (pattern == null) {
            return "";
        }
        Matcher matcher = pattern.matcher(head);
        return matcher.find() ? matcher.group(1) : "";
    }

    /**
     * The areas of {@code files}. {@code markers} holds the text of build files and readmes, keyed
     * by the same relative path a {@link SourceFile} uses. Paths under a build or dependency
     * directory are ignored.
     */
    public static List<Planned> areas(List<SourceFile> files, Map<String, String> markers) {
        List<SourceFile> kept = files == null ? List.of() : files.stream().filter(file -> !excluded(file.path())).toList();
        Map<String, String> texts = markers == null ? Map.of() : markers;
        List<String> detected = modules(texts);
        if (detected.size() < 2) {
            detected = sourceRoots(kept);
        }
        List<String> modules = List.copyOf(detected);
        if (modules.size() < 2) {
            return leaves(plan("", kept, texts));
        }
        List<Planned> planned = new ArrayList<>();
        for (String module : modules) {
            String prefix = module + "/";
            List<SourceFile> inside = kept.stream().filter(file -> file.path().startsWith(prefix)).toList();
            if (!inside.isEmpty()) {
                planned.add(plan(prefix, inside, texts));
            }
        }
        List<SourceFile> outside = kept.stream()
                .filter(file -> modules.stream().noneMatch(module -> file.path().startsWith(module + "/")))
                .toList();
        if (!outside.isEmpty()) {
            planned.add(plan("", outside, texts));
        }
        if (planned.isEmpty()) {
            return leaves(plan("", kept, texts));
        }
        return flatten(planned);
    }

    /**
     * SHA-256 of {@code commit} and the areas' source hashes, areas sorted by id. The same files
     * at the same commit produce the same fingerprint.
     */
    public static String fingerprint(String commit, List<ArchitectureArea> areas) {
        StringBuilder body = new StringBuilder(commit == null ? "" : commit).append('\n');
        List<ArchitectureArea> sorted = new ArrayList<>(areas == null ? List.of() : areas);
        sorted.sort(Comparator.comparing(ArchitectureArea::id));
        for (ArchitectureArea area : sorted) {
            body.append(area.id()).append(' ').append(area.sourceHash()).append('\n');
        }
        return TextDigest.sha256(body.toString());
    }

    /**
     * SHA-256 of the narrative and every brief, briefs sorted by area id. Adding or replacing a
     * brief changes the hash. The same pieces in any order do not.
     */
    public static String understanding(String narrative, List<AreaBrief> briefs) {
        StringBuilder body = new StringBuilder(narrative == null ? "" : narrative.strip()).append('\n');
        List<AreaBrief> sorted = new ArrayList<>(briefs == null ? List.of() : briefs);
        sorted.sort(Comparator.comparing(AreaBrief::id));
        for (AreaBrief brief : sorted) {
            body.append(brief.id()).append('\n').append(brief.text().strip()).append('\n');
        }
        return TextDigest.sha256(body.toString());
    }

    /**
     * The excerpt a model is shown for one area: its build file, its readme, and its type names,
     * cut so the whole excerpt stays within {@link #EXCERPT_LIMIT}.
     */
    public static String excerpt(String build, String readme, List<String> typeNames) {
        String text = assembled(build, readme, typeNames, true).strip();
        return text.length() <= EXCERPT_LIMIT ? text : text.substring(0, EXCERPT_LIMIT);
    }

    private static int weight(String prefix, List<SourceFile> files, Map<String, String> markers) {
        return assembled(marker(prefix, markers), readme(prefix, markers),
                files.stream().map(SourceFile::typeName).filter(name -> !name.isBlank()).toList(), false).length();
    }

    /**
     * The build file, readme, and type names. {@code capped} stops once the prompt budget is full,
     * which is what a model is shown. The split decision uses the uncapped length.
     */
    private static String assembled(String build, String readme, List<String> typeNames, boolean capped) {
        StringBuilder body = new StringBuilder();
        append(body, "Build", build, capped);
        append(body, "Readme", readme, capped);
        if (typeNames != null && !typeNames.isEmpty() && (!capped || body.length() < EXCERPT_LIMIT)) {
            body.append("Types:\n");
            for (String name : typeNames) {
                if (name == null || name.isBlank()) {
                    continue;
                }
                String line = name.strip();
                if (capped && body.length() + line.length() + 1 > EXCERPT_LIMIT) {
                    break;
                }
                body.append(line).append('\n');
            }
        }
        return body.toString();
    }

    private static void append(StringBuilder body, String label, String text, boolean capped) {
        if (text == null || text.isBlank() || (capped && body.length() >= EXCERPT_LIMIT)) {
            return;
        }
        String section = label + ":\n" + text.strip() + "\n";
        if (!capped) {
            body.append(section);
            return;
        }
        int room = EXCERPT_LIMIT - body.length();
        body.append(section.length() <= room ? section : section.substring(0, room));
    }

    private static Planned plan(String prefix, List<SourceFile> files, Map<String, String> markers) {
        if (weight(prefix, files, markers) <= EXCERPT_LIMIT) {
            return leaf(prefix, files);
        }
        Map<String, List<SourceFile>> groups = children(prefix, files);
        List<String> directories = groups.keySet().stream().filter(key -> !key.isEmpty()).toList();
        List<SourceFile> leftover = groups.getOrDefault("", List.of());
        if (directories.size() >= 2) {
            List<Planned> planned = new ArrayList<>();
            for (String directory : directories) {
                planned.add(plan(prefix + directory + "/", groups.get(directory), markers));
            }
            if (!leftover.isEmpty()) {
                planned.add(leaf(prefix, leftover));
            }
            return new Planned(null, null, null, List.of(), flatten(planned));
        }
        if (directories.size() == 1 && leftover.isEmpty()) {
            return plan(prefix + directories.get(0) + "/", groups.get(directories.get(0)), markers);
        }
        if (directories.size() == 1) {
            List<Planned> planned = new ArrayList<>();
            planned.add(plan(prefix + directories.get(0) + "/", groups.get(directories.get(0)), markers));
            planned.add(leaf(prefix, leftover));
            return new Planned(null, null, null, List.of(), flatten(planned));
        }
        return leaf(prefix, files);
    }

    private static List<Planned> leaves(Planned planned) {
        return planned.children().isEmpty() ? List.of(planned) : planned.children();
    }

    private static List<Planned> flatten(List<Planned> planned) {
        List<Planned> leaves = new ArrayList<>();
        for (Planned item : planned) {
            if (item.children().isEmpty()) {
                leaves.add(item);
            }
            else {
                leaves.addAll(item.children());
            }
        }
        leaves.sort(Comparator.comparing(Planned::id));
        return List.copyOf(leaves);
    }

    private static Planned leaf(String prefix, List<SourceFile> files) {
        String id = prefix.isEmpty() ? "root" : prefix.substring(0, prefix.length() - 1);
        String segment = prefix.isEmpty() ? "root" : id.substring(id.lastIndexOf('/') + 1);
        String hash = sourceHash(files);
        return new Planned(id, segment + " (" + files.size() + " files)", hash, List.copyOf(files), List.of());
    }

    private static String sourceHash(List<SourceFile> files) {
        StringBuilder body = new StringBuilder();
        files.stream().sorted(Comparator.comparing(SourceFile::path)).forEach(file -> body.append(file.path())
                .append(' ').append(file.blobHash()).append('\n'));
        return TextDigest.sha256(body.toString());
    }

    /** The build file under {@code prefix}, or empty when that area has none. */
    public static String marker(String prefix, Map<String, String> markers) {
        for (String name : List.of("pom.xml", "build.gradle", "build.gradle.kts", "package.json", "go.mod")) {
            String text = markers.get(prefix + name);
            if (text != null && !text.isBlank()) {
                return text;
            }
        }
        return "";
    }

    /** The readme under {@code prefix}, or empty when that area has none. */
    public static String readme(String prefix, Map<String, String> markers) {
        for (String name : List.of("README.md", "README.rst", "README")) {
            String text = markers.get(prefix + name);
            if (text != null && !text.isBlank()) {
                return text;
            }
        }
        return "";
    }

    private static Map<String, List<SourceFile>> children(String prefix, List<SourceFile> files) {
        Map<String, List<SourceFile>> groups = new LinkedHashMap<>();
        for (SourceFile file : files) {
            String rest = file.path().substring(prefix.length());
            int slash = rest.indexOf('/');
            String child = slash < 0 ? "" : rest.substring(0, slash);
            groups.computeIfAbsent(child, key -> new ArrayList<>()).add(file);
        }
        return groups;
    }

    private static List<String> modules(Map<String, String> markers) {
        List<String> maven = maven(markers.get("pom.xml"));
        if (maven.size() > 1) {
            return maven;
        }
        List<String> gradle = gradle(first(markers, "settings.gradle", "settings.gradle.kts"));
        if (gradle.size() > 1) {
            return gradle;
        }
        List<String> workspaces = workspaces(markers.get("package.json"), markers.keySet());
        if (workspaces.size() > 1) {
            return workspaces;
        }
        List<String> go = go(markers.keySet());
        return go.size() > 1 ? go : List.of();
    }

    private static String first(Map<String, String> markers, String... names) {
        for (String name : names) {
            String text = markers.get(name);
            if (text != null) {
                return text;
            }
        }
        return "";
    }

    private static List<String> maven(String pom) {
        if (pom == null || pom.isBlank()) {
            return List.of();
        }
        List<String> modules = new ArrayList<>();
        Matcher matcher = MAVEN_MODULE.matcher(pom);
        while (matcher.find()) {
            String module = safe(matcher.group(1));
            if (module != null) {
                modules.add(module);
            }
        }
        return modules;
    }

    private static List<String> gradle(String settings) {
        if (settings.isBlank()) {
            return List.of();
        }
        List<String> modules = new ArrayList<>();
        Matcher includes = GRADLE_INCLUDE.matcher(settings);
        while (includes.find()) {
            Matcher quoted = QUOTED.matcher(includes.group(1));
            while (quoted.find()) {
                String raw = quoted.group(1).strip();
                if (raw.startsWith(":")) {
                    raw = raw.substring(1).replace(':', '/');
                }
                String module = safe(raw);
                if (module != null) {
                    modules.add(module);
                }
            }
        }
        return modules;
    }

    private static List<String> workspaces(String manifest, Set<String> paths) {
        if (manifest == null || manifest.isBlank()) {
            return List.of();
        }
        JsonNode root;
        try {
            root = JSON.readTree(manifest);
        }
        catch (RuntimeException ex) {
            return List.of();
        }
        JsonNode workspaces = root.path("workspaces");
        JsonNode listed = workspaces.isArray() ? workspaces : workspaces.path("packages");
        if (!listed.isArray()) {
            return List.of();
        }
        List<String> modules = new ArrayList<>();
        for (JsonNode item : listed) {
            String pattern = item.asString("").strip();
            if (pattern.endsWith("/*")) {
                String parent = pattern.substring(0, pattern.length() - 2);
                modules.addAll(childrenOf(paths, parent));
            }
            else {
                String module = safe(pattern);
                if (module != null) {
                    modules.add(module);
                }
            }
        }
        return modules;
    }

    private static List<String> childrenOf(Set<String> paths, String parent) {
        String prefix = parent.isEmpty() ? "" : parent + "/";
        Map<String, String> found = new LinkedHashMap<>();
        for (String path : paths) {
            if (!path.startsWith(prefix) || path.equals(prefix)) {
                continue;
            }
            String rest = path.substring(prefix.length());
            int slash = rest.indexOf('/');
            if (slash > 0) {
                found.putIfAbsent(prefix + rest.substring(0, slash), prefix + rest.substring(0, slash));
            }
        }
        return List.copyOf(found.keySet());
    }

    private static List<String> go(Set<String> paths) {
        List<String> modules = new ArrayList<>();
        for (String path : paths) {
            if (!path.endsWith("go.mod") || path.equals("go.mod")) {
                continue;
            }
            String directory = path.substring(0, path.length() - "go.mod".length());
            if (directory.endsWith("/")) {
                directory = directory.substring(0, directory.length() - 1);
            }
            String module = safe(directory);
            if (module != null) {
                modules.add(module);
            }
        }
        return modules;
    }

    private static List<String> sourceRoots(List<SourceFile> files) {
        Map<String, Boolean> roots = new LinkedHashMap<>();
        for (SourceFile file : files) {
            int slash = file.path().indexOf('/');
            if (slash > 0) {
                String top = file.path().substring(0, slash);
                if (SOURCE_ROOTS.contains(top)) {
                    roots.putIfAbsent(top, true);
                }
            }
        }
        return List.copyOf(roots.keySet());
    }

    private static String safe(String module) {
        String value = module.strip().replace('\\', '/');
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.isBlank() || value.startsWith("/") || value.contains("..")) {
            return null;
        }
        return value;
    }

    /** Whether {@code path} is a build output, a dependency directory, or a file inside one. */
    public static boolean excluded(String path) {
        for (String segment : path.split("/")) {
            if (segment.equals(".git") || segment.equals("target") || segment.equals("build")
                    || segment.equals("node_modules") || segment.equals("dist") || segment.equals("out")
                    || segment.equals(".gradle") || segment.equals("vendor")) {
                return true;
            }
        }
        return false;
    }

    /**
     * One area as planned, or a split whose leaves are {@link #children()}. A leaf has an id, a
     * one-line description, the source hash, and the files that hash covers.
     */
    public record Planned(String id, String line, String sourceHash, List<SourceFile> files, List<Planned> children) {

        public Planned {
            files = files == null ? List.of() : List.copyOf(files);
            children = children == null ? List.of() : List.copyOf(children);
        }

        /** The area a run stores. Only a leaf has one. */
        public ArchitectureArea area() {
            return new ArchitectureArea(this.id, this.line, this.sourceHash);
        }
    }
}
