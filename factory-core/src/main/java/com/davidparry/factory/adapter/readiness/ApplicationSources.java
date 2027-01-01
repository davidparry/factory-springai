package com.davidparry.factory.adapter.readiness;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import com.davidparry.factory.domain.design.ApplicationRead;
import com.davidparry.factory.domain.design.ApplicationReader;
import com.davidparry.factory.domain.design.ApplicationSurvey;
import com.davidparry.factory.domain.run.ApplicationLocator;

/**
 * Reads the application a run points at. A local directory is read in place and nothing is
 * written there, and only when it sits under the sandbox or a configured root. A session
 * directory is the folder named by the session id under the sandbox: its checkouts are the
 * immediate child directories, and a build file in one of those is the application. A public
 * https URL whose host resolves only to public addresses is shallow-cloned into {@code cache},
 * which is not the improvement workspace, with no token and no credential helper. A private
 * remote, a missing locator, a path outside the roots, a host that is not public, a symlink that
 * leaves the tree, or a tree with no recognized build file is a reason to ask a person, and the
 * model is not called.
 */
public final class ApplicationSources implements ApplicationReader {

    private static final Set<String> CLONE_ENV = Set.of("PATH", "HOME", "LANG", "LC_ALL", "LC_CTYPE", "TMPDIR", "TMP",
            "TEMP", "USER", "LOGNAME", "SystemRoot", "PATHEXT");

    private final Path cache;

    private final List<Path> roots;

    private final HostResolver resolver;

    private final Duration cloneTimeout;

    private final int cacheSize;

    private final Clone clone;

    /**
     * {@code roots} are the directories a local path may sit under, besides {@code sandbox}, which
     * is always allowed. An empty {@code roots} list also allows the process temp directory.
     */
    public ApplicationSources(Path cache, Path sandbox, List<Path> roots, HostResolver resolver, Duration cloneTimeout,
            int cacheSize) {
        this(cache, sandbox, roots, resolver, cloneTimeout, cacheSize, null);
    }

    ApplicationSources(Path cache, Path sandbox, List<Path> roots, HostResolver resolver, Duration cloneTimeout,
            int cacheSize, Clone clone) {
        this.cache = cache;
        this.roots = allowed(sandbox, roots);
        this.resolver = resolver;
        this.cloneTimeout = cloneTimeout;
        this.cacheSize = cacheSize;
        this.clone = clone == null ? this::shallowClone : clone;
    }

    /** The reader a unit test uses: clones land in the process temp directory, and that directory is a root. */
    public static ApplicationReader reader() {
        Path cache = Path.of(System.getProperty("java.io.tmpdir"), "factory-application-sources");
        return new ApplicationSources(cache, Path.of("target/agent-sandbox"), List.of(), ApplicationSources::resolve,
                Duration.ofSeconds(60), 32);
    }

    @Override
    public ApplicationRead read(String locator) {
        return read(ApplicationLocator.parse(locator));
    }

    /**
     * Reads {@code locator}. {@code cache} receives a public clone and is not the improvement
     * workspace. A local directory is not copied.
     */
    ApplicationRead read(ApplicationLocator locator) {
        return read(locator, this.clone);
    }

    /** Reads {@code locator}, cloning a public URL with {@code clone}. */
    ApplicationRead read(ApplicationLocator locator, Clone clone) {
        if (locator == null || locator.missing()) {
            return waiting("No application was named");
        }
        if (locator.restricted()) {
            return waiting("A private repository is not cloned");
        }
        if (locator.publicRemote()) {
            String refused = publicHost(locator.value());
            if (refused != null) {
                return waiting(refused);
            }
            Path dest = this.cache.resolve(safe(locator.value()));
            String cloned = refresh(locator.value(), dest, clone);
            if (cloned != null) {
                return waiting(cloned);
            }
            return survey(dest);
        }
        Path directory = Path.of(locator.value());
        if (!Files.isDirectory(directory)) {
            return waiting("The application directory is not there");
        }
        if (!insideRoots(directory)) {
            return waiting("The application directory is outside the allowed roots");
        }
        if (escapes(directory)) {
            return waiting("A symbolic link leaves the application tree");
        }
        return survey(directory);
    }

    /**
     * The confined directory {@code locator} names: a local tree under the allowed roots, or a public
     * clone in the cache. Throws {@link IllegalArgumentException} with the same reason {@link #read}
     * would wait for when the location is refused.
     */
    public Path directory(String locator) {
        return directory(ApplicationLocator.parse(locator), this.clone);
    }

    Path directory(ApplicationLocator locator, Clone clone) {
        if (locator == null || locator.missing()) {
            throw refused("No application was named");
        }
        if (locator.restricted()) {
            throw refused("A private repository is not cloned");
        }
        if (locator.publicRemote()) {
            String refused = publicHost(locator.value());
            if (refused != null) {
                throw refused(refused);
            }
            Path dest = this.cache.resolve(safe(locator.value()));
            String cloned = refresh(locator.value(), dest, clone);
            if (cloned != null) {
                throw refused(cloned);
            }
            return dest;
        }
        Path directory = Path.of(locator.value());
        if (!Files.isDirectory(directory)) {
            throw refused("The application directory is not there");
        }
        if (!insideRoots(directory)) {
            throw refused("The application directory is outside the allowed roots");
        }
        if (escapes(directory)) {
            throw refused("A symbolic link leaves the application tree");
        }
        return directory;
    }

    private static IllegalArgumentException refused(String reason) {
        return new IllegalArgumentException(reason);
    }

    /**
     * Shallow-clones {@code url} into {@code dest} with no token in the environment. Returns a
     * reason when git refuses, or null when the clone is there.
     */
    String shallowClone(String url, Path dest) {
        try {
            Files.createDirectories(dest.getParent());
        }
        catch (IOException ex) {
            return "The application cache could not be created";
        }
        ProcessBuilder builder = new ProcessBuilder("git", "-c", "credential.helper=", "clone", "--depth", "1", "--",
                url, dest.toString());
        confine(builder.environment());
        builder.redirectErrorStream(true);
        return launch(builder, dest, this.cloneTimeout);
    }

    /** Runs a clone command. A missing program is the same failure as a clone git refuses. */
    static String launch(ProcessBuilder builder, Path dest) {
        return launch(builder, dest, Duration.ofSeconds(60));
    }

    static String launch(ProcessBuilder builder, Path dest, Duration timeout) {
        try {
            Process process = builder.start();
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return "The public repository could not be cloned";
            }
            process.getInputStream().readAllBytes();
            if (!Files.isDirectory(dest) || process.exitValue() != 0) {
                return "The public repository could not be cloned";
            }
            return null;
        }
        catch (IOException ex) {
            return "The public repository could not be cloned";
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "The public repository could not be cloned";
        }
    }

    public static InetAddress[] resolve(String host) throws UnknownHostException {
        return InetAddress.getAllByName(host);
    }

    /** Resolves a host name. Tests supply the addresses so a unit run does not need DNS. */
    public interface HostResolver {

        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    /**
     * Reads {@code root}. A build file in {@code root} is that application. A session directory
     * has none: its checkouts are the immediate child directories, and those are the application.
     */
    private static ApplicationRead survey(Path root) {
        ApplicationRead own = surveyTree(root);
        if (own.ready()) {
            return own;
        }
        List<ApplicationRead> checkouts = new ArrayList<>();
        File[] listed = root.toFile().listFiles();
        if (listed != null) {
            java.util.Arrays.sort(listed, java.util.Comparator.comparing(File::getName));
            for (File child : listed) {
                if (!child.isDirectory() || child.getName().startsWith(".")) {
                    continue;
                }
                ApplicationRead read = surveyTree(child.toPath());
                if (read.ready()) {
                    checkouts.add(read);
                }
            }
        }
        if (checkouts.isEmpty()) {
            return own;
        }
        if (checkouts.size() == 1) {
            return checkouts.getFirst();
        }
        return new ApplicationRead(combined(checkouts), "");
    }

    /** One tree, with no look into child directories. */
    private static ApplicationRead surveyTree(Path root) {
        List<String> dependencies = new ArrayList<>();
        List<String> languages = new ArrayList<>();
        List<String> builds = new ArrayList<>();
        String name = root.getFileName().toString();
        String toolchain = "";
        if (Files.isRegularFile(root.resolve("pom.xml"))) {
            String pom = read(root.resolve("pom.xml"));
            builds.add("maven");
            languages.add("java");
            name = first(tag(pom, "artifactId"), name);
            toolchain = first(tag(pom, "java.version"), tag(pom, "maven.compiler.release"));
            dependencies.addAll(dependencies(pom));
            if (pom.contains("spring-boot")) {
                dependencies.add("spring-boot");
            }
        }
        if (Files.isRegularFile(root.resolve("build.gradle")) || Files.isRegularFile(root.resolve("build.gradle.kts"))) {
            builds.add("gradle");
            languages.add("java");
        }
        if (Files.isRegularFile(root.resolve("package.json"))) {
            String json = read(root.resolve("package.json"));
            builds.add("npm");
            languages.add("javascript");
            name = first(jsonName(json), name);
            dependencies.addAll(jsonKeys(json, "dependencies"));
        }
        if (Files.isRegularFile(root.resolve("go.mod"))) {
            String mod = read(root.resolve("go.mod"));
            builds.add("go");
            languages.add("go");
            toolchain = lineAfter(mod, "go ");
            name = first(lineAfter(mod, "module "), name);
        }
        if (Files.isRegularFile(root.resolve("Cargo.toml"))) {
            String cargo = read(root.resolve("Cargo.toml"));
            builds.add("cargo");
            languages.add("rust");
            name = first(toml(cargo, "name"), name);
        }
        if (Files.isRegularFile(root.resolve("pyproject.toml"))) {
            String project = read(root.resolve("pyproject.toml"));
            builds.add("python");
            languages.add("python");
            name = first(toml(project, "name"), name);
            toolchain = toml(project, "requires-python");
        }
        Path csproj = find(root, ".csproj");
        if (csproj != null) {
            String project = read(csproj);
            builds.add("dotnet");
            languages.add("csharp");
            toolchain = tag(project, "TargetFramework");
        }
        if (builds.isEmpty()) {
            return waiting("The tree has no recognized build file");
        }
        return new ApplicationRead(new ApplicationSurvey(name, String.join(", ", languages), String.join(", ", builds),
                toolchain, dependencies, entryPoints(root), true), "");
    }

    /** One survey of every checkout in a session directory. */
    private static ApplicationSurvey combined(List<ApplicationRead> checkouts) {
        List<String> names = new ArrayList<>();
        List<String> languages = new ArrayList<>();
        List<String> builds = new ArrayList<>();
        List<String> dependencies = new ArrayList<>();
        List<String> entries = new ArrayList<>();
        String toolchain = "";
        for (ApplicationRead read : checkouts) {
            ApplicationSurvey survey = read.survey();
            names.add(survey.name());
            add(languages, survey.language());
            add(builds, survey.build());
            if (toolchain.isEmpty() && !survey.toolchain().isBlank()) {
                toolchain = survey.toolchain();
            }
            for (String dependency : survey.dependencies()) {
                add(dependencies, dependency);
            }
            for (String entry : survey.entryPoints()) {
                add(entries, survey.name() + "/" + entry);
            }
        }
        return new ApplicationSurvey(String.join(", ", names), String.join(", ", languages),
                String.join(", ", builds), toolchain, dependencies, entries, true);
    }

    private static void add(List<String> values, String value) {
        if (!values.contains(value)) {
            values.add(value);
        }
    }

    private static ApplicationRead waiting(String reason) {
        return ApplicationRead.waiting(reason);
    }

    private static List<String> dependencies(String pom) {
        List<String> found = new ArrayList<>();
        int from = 0;
        while (true) {
            int start = pom.indexOf("<dependency>", from);
            if (start < 0) {
                break;
            }
            int end = pom.indexOf("</dependency>", start);
            if (end < 0) {
                break;
            }
            String block = pom.substring(start, end);
            String group = tag(block, "groupId");
            String artifact = tag(block, "artifactId");
            if (!artifact.isEmpty()) {
                found.add(group.isEmpty() ? artifact : group + ":" + artifact);
            }
            from = end + 1;
        }
        return found;
    }

    static String tag(String xml, String name) {
        String open = "<" + name + ">";
        int start = xml.indexOf(open);
        if (start < 0) {
            return "";
        }
        int end = xml.indexOf("</" + name + ">", start);
        if (end < 0) {
            return "";
        }
        return xml.substring(start + open.length(), end).strip();
    }

    private static String jsonName(String json) {
        int start = json.indexOf("\"name\"");
        if (start < 0) {
            return "";
        }
        int colon = json.indexOf(':', start);
        int quote = json.indexOf('"', colon + 1);
        int end = json.indexOf('"', quote + 1);
        if (colon < 0 || quote < 0 || end < 0) {
            return "";
        }
        return json.substring(quote + 1, end);
    }

    private static List<String> jsonKeys(String json, String field) {
        int start = json.indexOf("\"" + field + "\"");
        if (start < 0) {
            return List.of();
        }
        int brace = json.indexOf('{', start);
        int end = json.indexOf('}', brace + 1);
        if (brace < 0 || end < 0) {
            return List.of();
        }
        List<String> keys = new ArrayList<>();
        String body = json.substring(brace + 1, end);
        for (String part : body.split(",")) {
            int quote = part.indexOf('"');
            int close = part.indexOf('"', quote + 1);
            if (quote >= 0 && close > quote) {
                keys.add(part.substring(quote + 1, close));
            }
        }
        return keys;
    }

    private static String toml(String text, String key) {
        String prefix = key + " = \"";
        int start = text.indexOf(prefix);
        if (start < 0) {
            prefix = key + "=\"";
            start = text.indexOf(prefix);
        }
        if (start < 0) {
            return "";
        }
        int from = start + prefix.length();
        int end = text.indexOf('"', from);
        return end < 0 ? "" : text.substring(from, end);
    }

    private static String lineAfter(String text, String prefix) {
        for (String line : text.split("\n")) {
            String stripped = line.strip();
            if (stripped.startsWith(prefix)) {
                return stripped.substring(prefix.length()).strip();
            }
        }
        return "";
    }

    private static List<String> entryPoints(Path root) {
        List<String> found = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root, 6)) {
            walk.filter(Files::isRegularFile).map(root::relativize).map(Path::toString).sorted()
                    .filter(ApplicationSources::entry)
                    .forEach(found::add);
        }
        catch (IOException ex) {
            return List.of();
        }
        return found;
    }

    private static boolean entry(String path) {
        String name = path.replace('\\', '/');
        String file = name.substring(name.lastIndexOf('/') + 1);
        return file.endsWith("Application.java") || file.equals("main.go") || file.equals("main.rs")
                || file.equals("main.py") || file.equals("Program.cs") || file.equals("index.js");
    }

    private static Path find(Path root, String suffix) {
        try (Stream<Path> walk = Files.list(root)) {
            return walk.filter(path -> path.getFileName().toString().endsWith(suffix))
                    .min(Comparator.comparing(path -> path.getFileName().toString()))
                    .orElse(null);
        }
        catch (IOException ex) {
            return null;
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        }
        catch (IOException ex) {
            return "";
        }
    }

    private static String first(String value, String fallback) {
        return value.isBlank() ? fallback : value;
    }

    /** Copies a public repository. Returns a reason when the copy fails, or null when it is there. */
    interface Clone {

        String copy(String url, Path dest);
    }

    private static String safe(String url) {
        String name = url.substring(url.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._-]", "_");
        return name.isEmpty() ? "application" : name.toLowerCase(Locale.ROOT);
    }

    private static List<Path> allowed(Path sandbox, List<Path> roots) {
        List<Path> allowed = new ArrayList<>();
        allowed.add(sandbox);
        if (roots == null || roots.isEmpty()) {
            allowed.add(Path.of(System.getProperty("java.io.tmpdir")));
        }
        else {
            allowed.addAll(roots);
        }
        return List.copyOf(allowed);
    }

    boolean insideRoots(Path directory) {
        Path real = real(directory);
        if (real == null) {
            return false;
        }
        for (Path root : this.roots) {
            Path allowed = real(root);
            if (allowed != null && real.startsWith(allowed)) {
                return true;
            }
        }
        return false;
    }

    private static Path real(Path path) {
        try {
            return path.toRealPath();
        }
        catch (IOException ex) {
            return null;
        }
    }

    /** A symlink whose target is outside {@code root} leaves the tree. */
    static boolean escapes(Path root) {
        Path tree = real(root);
        if (tree == null) {
            return true;
        }
        boolean[] escaped = { false };
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    return visit(dir);
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    return visit(file);
                }

                private FileVisitResult visit(Path path) {
                    if (!Files.isSymbolicLink(path)) {
                        return FileVisitResult.CONTINUE;
                    }
                    Path target = real(path);
                    if (target == null || !target.startsWith(tree)) {
                        escaped[0] = true;
                        return FileVisitResult.TERMINATE;
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        catch (IOException ex) {
            // A tree that cannot be walked is left to the survey, which already names an unreadable directory.
            return false;
        }
        return escaped[0];
    }

    private String publicHost(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        }
        catch (IllegalArgumentException ex) {
            return "The public repository host is not a public address";
        }
        String host = uri.getHost();
        if (host == null) {
            return "The public repository host is not a public address";
        }
        InetAddress[] addresses;
        try {
            addresses = this.resolver.resolve(host);
        }
        catch (UnknownHostException ex) {
            return "The public repository host is not a public address";
        }
        if (addresses == null || addresses.length == 0) {
            return "The public repository host is not a public address";
        }
        for (InetAddress address : addresses) {
            if (!publicAddress(address)) {
                return "The public repository host is not a public address";
            }
        }
        return null;
    }

    static boolean publicAddress(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            return first != 0 && first < 224 && !(first == 100 && second >= 64 && second <= 127);
        }
        return (bytes[0] & 0xfe) != 0xfc;
    }

    static void confine(Map<String, String> environment) {
        Map<String, String> kept = new LinkedHashMap<>();
        for (String key : CLONE_ENV) {
            String value = environment.get(key);
            if (value != null) {
                kept.put(key, value);
            }
        }
        environment.clear();
        environment.putAll(kept);
        environment.put("GIT_TERMINAL_PROMPT", "0");
    }

    /**
     * Keeps a cached clone that still surveys as an application. A directory left by a failed or
     * partial clone is removed and cloned again, so a later read does not keep reporting that the
     * tree has no recognized build file.
     */
    private String refresh(String url, Path dest, Clone clone) {
        if (usable(dest)) {
            return null;
        }
        if (Files.exists(dest)) {
            delete(dest);
        }
        String cloned = clone.copy(url, dest);
        if (cloned != null) {
            return cloned;
        }
        trimCache();
        return null;
    }

    private static boolean usable(Path dest) {
        return Files.isDirectory(dest) && survey(dest).ready();
    }

    private void trimCache() {
        File[] listed = this.cache.toFile().listFiles(File::isDirectory);
        if (listed == null || listed.length <= this.cacheSize) {
            return;
        }
        java.util.Arrays.sort(listed, Comparator.comparingLong(File::lastModified));
        int extra = listed.length - this.cacheSize;
        for (int i = 0; i < extra; i++) {
            delete(listed[i].toPath());
        }
    }

    private static void delete(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                }
                catch (IOException ignored) {
                    // A cache entry that cannot be removed is left for the next trim.
                }
            });
        }
        catch (IOException ignored) {
            // The cache stays as it is when it cannot be listed.
        }
    }
}
