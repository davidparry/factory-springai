package com.davidparry.factory.adapter.pass;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

import com.davidparry.factory.domain.design.ApplicationSurvey;

/**
 * Reads the application a run points at, without writing to it and without a credential. A local
 * directory is read in place. A public git URL is cloned shallowly into a cache under the process
 * temporary directory, which is not the improvement git workspace, with credential helpers and
 * token variables cleared. A private URL, a missing locator, or a tree with no recognized build
 * manifest is reported and not opened for a model.
 */
public final class ApplicationSources {

    /** The run named no application. */
    public static final String NO_APPLICATION = "no-application";

    /** The tree has no recognized build manifest. */
    public static final String UNRECOGNIZED = "unrecognized-application";

    /** The locator needs a credential, or the public clone failed. */
    public static final String PRIVATE = "private-application";

    private static final int MAX_ENTRY_FILES = 40;

    private static final int MAX_ENTRY_BYTES = 65_536;

    private static final Set<String> SKIP = Set.of("target", "build", "node_modules", ".git", "dist", "vendor",
            "out");

    private static final List<String> TOKEN_VARIABLES = List.of("GH_TOKEN", "GITHUB_TOKEN", "GIT_ASKPASS",
            "SSH_AUTH_SOCK");

    private final Path cache;

    public ApplicationSources() {
        this(Path.of(System.getProperty("java.io.tmpdir"), "factory-application-survey"));
    }

    /** Surveys clones under {@code cache}. Tests pass a directory of their own. */
    ApplicationSources(Path cache) {
        this.cache = cache;
    }

    /** The survey of {@code locator}, or why it cannot be read. */
    public SurveyResult survey(String locator) {
        String value = locator == null ? "" : locator.trim();
        if (value.isEmpty()) {
            return new SurveyResult.Blocked(NO_APPLICATION);
        }
        if (privateRemote(value)) {
            return new SurveyResult.Blocked(PRIVATE);
        }
        Path tree;
        if (remote(value)) {
            Optional<Path> cloned = clonePublic(value);
            if (cloned.isEmpty()) {
                return new SurveyResult.Blocked(PRIVATE);
            }
            tree = cloned.get();
        }
        else {
            tree = Path.of(value);
            if (!Files.isDirectory(tree)) {
                return new SurveyResult.Blocked(UNRECOGNIZED);
            }
        }
        List<ApplicationSurvey> found = manifests(tree);
        if (found.isEmpty()) {
            return new SurveyResult.Blocked(UNRECOGNIZED);
        }
        return new SurveyResult.Ready(combine(found), tree);
    }

    /** A git URL that carries a user, or an SSH URL. Neither is cloned. */
    static boolean privateRemote(String locator) {
        String value = locator.trim();
        if (value.startsWith("git@") || value.startsWith("ssh://")) {
            return true;
        }
        int scheme = value.indexOf("://");
        if (scheme < 0) {
            return false;
        }
        int slash = value.indexOf('/', scheme + 3);
        String authority = slash < 0 ? value.substring(scheme + 3) : value.substring(scheme + 3, slash);
        return authority.contains("@");
    }

    private static boolean remote(String locator) {
        return locator.startsWith("http://") || locator.startsWith("https://") || locator.startsWith("git://")
                || locator.startsWith("file:");
    }

    private Optional<Path> clonePublic(String url) {
        try {
            Files.createDirectories(this.cache);
            Path dest = this.cache.resolve(digest(url));
            if (Files.isDirectory(dest) && !manifests(dest).isEmpty()) {
                return Optional.of(dest);
            }
            if (Files.exists(dest)) {
                delete(dest);
            }
            Path home = Files.createTempDirectory(this.cache, "home-");
            ProcessBuilder builder = cloneCommand(url, dest, home);
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            Process process = builder.start();
            boolean finished = process.waitFor(60, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return Optional.empty();
            }
            if (process.exitValue() != 0 || !Files.isDirectory(dest)) {
                return Optional.empty();
            }
            return Optional.of(dest);
        }
        catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return Optional.empty();
        }
    }

    /**
     * The shallow clone of {@code url} into {@code dest}. Credential helpers are turned off, and
     * token variables are removed from the child environment. No factory token is read or sent.
     */
    static ProcessBuilder cloneCommand(String url, Path dest, Path home) {
        ProcessBuilder builder = new ProcessBuilder("git", "-c", "credential.helper=", "clone", "--depth", "1", "--",
                url, dest.toString());
        builder.directory(dest.getParent().toFile());
        Map<String, String> environment = builder.environment();
        environment.put("GIT_TERMINAL_PROMPT", "0");
        environment.put("GIT_CONFIG_NOSYSTEM", "1");
        environment.put("GIT_CONFIG_GLOBAL", "/dev/null");
        environment.put("HOME", home.toString());
        TOKEN_VARIABLES.forEach(environment::remove);
        return builder;
    }

    private static String digest(String url) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 12);
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void delete(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
            for (Path path : paths) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static List<ApplicationSurvey> manifests(Path root) {
        List<ApplicationSurvey> found = new ArrayList<>();
        read(root.resolve("pom.xml")).flatMap(ApplicationSources::maven).ifPresent(found::add);
        read(root.resolve("build.gradle.kts")).flatMap(text -> gradle(root, text, true)).ifPresent(found::add);
        read(root.resolve("build.gradle")).flatMap(text -> gradle(root, text, false)).ifPresent(found::add);
        read(root.resolve("package.json")).flatMap(ApplicationSources::node).ifPresent(found::add);
        read(root.resolve("go.mod")).flatMap(ApplicationSources::go).ifPresent(found::add);
        read(root.resolve("Cargo.toml")).flatMap(ApplicationSources::cargo).ifPresent(found::add);
        read(root.resolve("pyproject.toml")).flatMap(ApplicationSources::python).ifPresent(found::add);
        try (Stream<Path> listed = Files.list(root)) {
            listed.filter(path -> path.getFileName().toString().endsWith(".csproj")).sorted()
                    .forEach(path -> read(path).flatMap(text -> dotnet(path, text)).ifPresent(found::add));
        }
        catch (IOException ex) {
            return List.of();
        }
        for (int i = 0; i < found.size(); i++) {
            ApplicationSurvey survey = found.get(i);
            if (survey.entryPoints().isEmpty()) {
                found.set(i, new ApplicationSurvey(survey.name(), survey.language(), survey.build(), survey.toolchain(),
                        survey.dependencies(), entries(root, survey.language()), survey.description()));
            }
        }
        return found;
    }

    private static ApplicationSurvey combine(List<ApplicationSurvey> parts) {
        if (parts.size() == 1) {
            return parts.getFirst();
        }
        return new ApplicationSurvey(join(parts.stream().map(ApplicationSurvey::name).toList()),
                join(parts.stream().map(ApplicationSurvey::language).toList()),
                join(parts.stream().map(ApplicationSurvey::build).toList()),
                join(parts.stream().map(ApplicationSurvey::toolchain).toList()),
                parts.stream().flatMap(part -> part.dependencies().stream()).distinct().toList(),
                parts.stream().flatMap(part -> part.entryPoints().stream()).distinct().toList(),
                join(parts.stream().map(ApplicationSurvey::description).toList()));
    }

    private static String join(List<String> values) {
        return values.stream().filter(value -> value != null && !value.isBlank()).distinct()
                .reduce((left, right) -> left + ", " + right).orElse("");
    }

    private static Optional<ApplicationSurvey> maven(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setExpandEntityReferences(false);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            try {
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            }
            catch (IllegalArgumentException ignored) {
                // A parser that has no external-access attribute still has secure processing on.
            }
            Element project;
            try (InputStream input = new java.io.ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))) {
                project = factory.newDocumentBuilder().parse(input).getDocumentElement();
            }
            if (project == null || !"project".equals(local(project))) {
                return Optional.empty();
            }
            String language = xml.contains("kotlin-maven-plugin") ? "Kotlin" : "Java";
            Element properties = child(project, "properties");
            String toolchain = first(childText(properties, "java.version"),
                    childText(properties, "maven.compiler.release"), childText(properties, "maven.compiler.source"));
            return Optional.of(new ApplicationSurvey(childText(project, "artifactId"), language, "Maven", toolchain,
                    dependencies(child(project, "dependencies")), List.of(), childText(project, "description")));
        }
        catch (ParserConfigurationException | SAXException | IOException ex) {
            return Optional.empty();
        }
    }

    private static List<String> dependencies(Element dependencies) {
        if (dependencies == null) {
            return List.of();
        }
        List<String> coordinates = new ArrayList<>();
        for (Element dependency : children(dependencies, "dependency")) {
            String group = childText(dependency, "groupId");
            String artifact = childText(dependency, "artifactId");
            if (!artifact.isBlank()) {
                coordinates.add(group.isBlank() ? artifact : group + ":" + artifact);
            }
        }
        return coordinates;
    }

    private static Optional<ApplicationSurvey> gradle(Path root, String text, boolean kotlin) {
        String language = (kotlin || text.contains("kotlin")) ? "Kotlin" : "Java";
        String name = directoryName(root);
        String marker = "JavaLanguageVersion.of(";
        int toolchain = text.indexOf(marker);
        String version = "";
        if (toolchain >= 0) {
            version = between(text, toolchain + marker.length(), ')');
        }
        if (version.isBlank()) {
            version = quoted(text, "sourceCompatibility");
        }
        return Optional.of(new ApplicationSurvey(name, language, "Gradle", version, quotedCoordinates(text), List.of(),
                ""));
    }

    private static Optional<ApplicationSurvey> node(String text) {
        String name = jsonString(text, "name");
        if (name.isBlank()) {
            return Optional.empty();
        }
        boolean typescript = text.contains("\"typescript\"");
        String toolchain = "";
        int engines = text.indexOf("\"engines\"");
        if (engines >= 0) {
            toolchain = jsonString(text.substring(engines), "node");
        }
        List<String> dependencies = new ArrayList<>();
        dependencies.addAll(jsonKeys(text, "dependencies"));
        dependencies.addAll(jsonKeys(text, "devDependencies"));
        String main = jsonString(text, "main");
        return Optional.of(new ApplicationSurvey(name, typescript ? "TypeScript" : "JavaScript", "npm", toolchain,
                dependencies, main.isBlank() ? List.of() : List.of(main), ""));
    }

    private static Optional<ApplicationSurvey> go(String text) {
        String name = "";
        String toolchain = "";
        List<String> dependencies = new ArrayList<>();
        for (String line : text.split("\n")) {
            String trimmed = line.strip();
            if (trimmed.startsWith("module ")) {
                name = trimmed.substring("module ".length()).strip();
            }
            else if (trimmed.startsWith("go ")) {
                toolchain = trimmed.substring("go ".length()).strip();
            }
            else if (trimmed.startsWith("require ") || (!trimmed.isEmpty() && !trimmed.startsWith("//")
                    && !trimmed.startsWith("module") && !trimmed.startsWith("go ") && trimmed.contains(" v"))) {
                String module = trimmed.startsWith("require ") ? trimmed.substring("require ".length()).strip()
                        : trimmed;
                int space = module.indexOf(' ');
                if (space > 0) {
                    dependencies.add(module.substring(0, space));
                }
            }
        }
        return name.isBlank() ? Optional.empty()
                : Optional.of(new ApplicationSurvey(name, "Go", "Go", toolchain, dependencies, List.of(), ""));
    }

    private static Optional<ApplicationSurvey> cargo(String text) {
        String name = toml(text, "package", "name");
        if (name.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new ApplicationSurvey(name, "Rust", "Cargo", toml(text, "package", "rust-version"),
                tomlKeys(text, "dependencies"), List.of(), ""));
    }

    private static Optional<ApplicationSurvey> python(String text) {
        String name = toml(text, "project", "name");
        if (name.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new ApplicationSurvey(name, "Python", "Python", toml(text, "project", "requires-python"),
                pythonDependencies(text), List.of(), ""));
    }

    private static Optional<ApplicationSurvey> dotnet(Path project, String text) {
        String name = project.getFileName().toString();
        name = name.substring(0, name.length() - ".csproj".length());
        String toolchain = "";
        int target = text.indexOf("TargetFramework");
        if (target >= 0) {
            toolchain = between(text, text.indexOf('>', target) + 1, '<');
        }
        return Optional.of(new ApplicationSurvey(name, "C#", ".NET", toolchain, List.of(), List.of(name), ""));
    }

    private static List<String> entries(Path root, String language) {
        if (language.contains("Java") || language.contains("Kotlin")) {
            return javaEntries(root);
        }
        if (language.contains("Go")) {
            return goEntries(root);
        }
        return List.of();
    }

    private static List<String> javaEntries(Path root) {
        List<String> entries = new ArrayList<>();
        for (String source : List.of("src/main/java", "src/main/kotlin")) {
            Path dir = root.resolve(source);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(dir, 12)) {
                for (Path file : walk.filter(Files::isRegularFile).limit(MAX_ENTRY_FILES).toList()) {
                    if (SKIP.contains(file.getParent().getFileName().toString())) {
                        continue;
                    }
                    String text = readLimited(file);
                    if (text.contains("public static void main") || text.contains("fun main")) {
                        entries.add(className(dir, file));
                    }
                }
            }
            catch (IOException ex) {
                return entries;
            }
        }
        return entries;
    }

    private static List<String> goEntries(Path root) {
        List<String> entries = new ArrayList<>();
        if (Files.isRegularFile(root.resolve("main.go"))) {
            entries.add("main.go");
        }
        Path cmd = root.resolve("cmd");
        if (Files.isDirectory(cmd)) {
            try (Stream<Path> listed = Files.list(cmd)) {
                listed.filter(Files::isDirectory).map(path -> path.getFileName().toString()).sorted()
                        .forEach(entries::add);
            }
            catch (IOException ex) {
                return entries;
            }
        }
        return entries;
    }

    private static String className(Path source, Path file) {
        String relative = source.relativize(file).toString().replace('\\', '/');
        int dot = relative.lastIndexOf('.');
        String without = dot < 0 ? relative : relative.substring(0, dot);
        return without.replace('/', '.');
    }

    private static Optional<String> read(Path path) {
        if (!Files.isRegularFile(path) || Files.isSymbolicLink(path)) {
            return Optional.empty();
        }
        try {
            String text = Files.readString(path);
            return text.isBlank() ? Optional.empty() : Optional.of(text);
        }
        catch (IOException ex) {
            return Optional.empty();
        }
    }

    private static String readLimited(Path file) {
        try {
            long size = Files.size(file);
            if (size > MAX_ENTRY_BYTES) {
                return "";
            }
            return Files.readString(file);
        }
        catch (IOException ex) {
            return "";
        }
    }

    private static String directoryName(Path root) {
        Path name = root.getFileName();
        return name == null ? "" : name.toString();
    }

    private static String local(Element element) {
        String name = element.getLocalName();
        return name == null ? element.getTagName() : name;
    }

    private static Element child(Element parent, String name) {
        if (parent == null) {
            return null;
        }
        for (Element element : children(parent, name)) {
            return element;
        }
        return null;
    }

    private static List<Element> children(Element parent, String name) {
        List<Element> found = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && name.equals(local(element))) {
                found.add(element);
            }
        }
        return found;
    }

    private static String childText(Element parent, String name) {
        Element child = child(parent, name);
        if (child == null || child.getTextContent() == null) {
            return "";
        }
        return child.getTextContent().strip();
    }

    private static String first(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static String between(String text, int start, char end) {
        if (start < 0 || start >= text.length()) {
            return "";
        }
        int stop = text.indexOf(end, start);
        if (stop < 0) {
            return "";
        }
        return text.substring(start, stop).replace("\"", "").strip();
    }

    private static String quoted(String text, String key) {
        int at = text.indexOf(key);
        if (at < 0) {
            return "";
        }
        int quote = text.indexOf('\'', at);
        int other = text.indexOf('"', at);
        char mark = quote >= 0 && (other < 0 || quote < other) ? '\'' : '"';
        int open = text.indexOf(mark, at);
        if (open < 0) {
            return "";
        }
        int close = text.indexOf(mark, open + 1);
        return close < 0 ? "" : text.substring(open + 1, close).strip();
    }

    private static List<String> quotedCoordinates(String text) {
        List<String> coordinates = new ArrayList<>();
        int from = 0;
        while (from < text.length()) {
            int quote = text.indexOf('\'', from);
            int other = text.indexOf('"', from);
            if (quote < 0 && other < 0) {
                break;
            }
            char mark = quote >= 0 && (other < 0 || quote < other) ? '\'' : '"';
            int open = mark == '\'' ? quote : other;
            int close = text.indexOf(mark, open + 1);
            if (close < 0) {
                break;
            }
            String value = text.substring(open + 1, close);
            String[] parts = value.split(":");
            if (parts.length >= 2 && !parts[0].isBlank() && !parts[1].isBlank() && !parts[0].contains(" ")) {
                coordinates.add(parts[0] + ":" + parts[1]);
            }
            from = close + 1;
        }
        return coordinates.stream().distinct().toList();
    }

    private static String jsonString(String text, String key) {
        String marker = "\"" + key + "\"";
        int at = text.indexOf(marker);
        if (at < 0) {
            return "";
        }
        int colon = text.indexOf(':', at + marker.length());
        if (colon < 0) {
            return "";
        }
        int open = text.indexOf('"', colon + 1);
        if (open < 0) {
            return "";
        }
        int close = text.indexOf('"', open + 1);
        return close < 0 ? "" : text.substring(open + 1, close);
    }

    private static List<String> jsonKeys(String text, String object) {
        String marker = "\"" + object + "\"";
        int at = text.indexOf(marker);
        if (at < 0) {
            return List.of();
        }
        int open = text.indexOf('{', at + marker.length());
        int close = open < 0 ? -1 : text.indexOf('}', open);
        if (close < 0) {
            return List.of();
        }
        String body = text.substring(open + 1, close);
        List<String> keys = new ArrayList<>();
        int from = 0;
        while (from < body.length()) {
            int key = body.indexOf('"', from);
            if (key < 0) {
                break;
            }
            int end = body.indexOf('"', key + 1);
            if (end < 0) {
                break;
            }
            int colon = body.indexOf(':', end);
            if (colon >= 0 && body.substring(end + 1, colon).isBlank()) {
                keys.add(body.substring(key + 1, end));
            }
            from = end + 1;
        }
        return keys;
    }

    private static String toml(String text, String table, String key) {
        boolean inside = false;
        for (String line : text.split("\n")) {
            String trimmed = line.strip();
            if (trimmed.startsWith("[")) {
                inside = trimmed.equals("[" + table + "]");
                continue;
            }
            if (inside && trimmed.startsWith(key + " ") || inside && trimmed.startsWith(key + "=")) {
                int equals = trimmed.indexOf('=');
                if (equals < 0) {
                    return "";
                }
                return trimmed.substring(equals + 1).strip().replace("\"", "");
            }
        }
        return "";
    }

    private static List<String> tomlKeys(String text, String table) {
        boolean inside = false;
        List<String> keys = new ArrayList<>();
        for (String line : text.split("\n")) {
            String trimmed = line.strip();
            if (trimmed.startsWith("[")) {
                if (inside) {
                    break;
                }
                inside = trimmed.equals("[" + table + "]");
                continue;
            }
            if (inside && trimmed.contains("=")) {
                keys.add(trimmed.substring(0, trimmed.indexOf('=')).strip());
            }
        }
        return keys;
    }

    private static List<String> pythonDependencies(String text) {
        int at = text.indexOf("dependencies");
        if (at < 0) {
            return List.of();
        }
        int open = text.indexOf('[', at);
        int close = open < 0 ? -1 : text.indexOf(']', open);
        if (close < 0) {
            return List.of();
        }
        List<String> dependencies = new ArrayList<>();
        for (String part : text.substring(open + 1, close).split(",")) {
            String value = part.strip().replace("\"", "");
            int space = value.indexOf(' ');
            if (!value.isBlank()) {
                dependencies.add(space < 0 ? value : value.substring(0, space));
            }
        }
        return dependencies;
    }

    /** A survey that can be shown to the model, or a reason the step asks a person instead. */
    public sealed interface SurveyResult {

        /** The tree declared a build. {@code root} is the directory that was read. */
        record Ready(ApplicationSurvey survey, Path root) implements SurveyResult {
        }

        /** {@code reason} is why no model is asked. */
        record Blocked(String reason) implements SurveyResult {
        }
    }
}
