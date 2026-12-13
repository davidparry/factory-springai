package com.davidparry.factory.adapter.readiness;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.davidparry.factory.domain.design.ApplicationRead;
import com.davidparry.factory.domain.design.ApplicationReader;
import com.davidparry.factory.domain.design.ApplicationSurvey;
import com.davidparry.factory.domain.run.ApplicationLocator;

/**
 * Reads the application a run points at. A local directory is read in place and nothing is
 * written there. A session directory is the folder named by the session id under the sandbox:
 * its checkouts are the immediate child directories, and a build file in one of those is the
 * application. A public https URL is shallow-cloned into {@code cache}, which is not the
 * improvement workspace, with no token and no credential helper. A private remote, a missing
 * locator, or a tree with no recognized build file is a reason to ask a person, and the model
 * is not called.
 */
public final class ApplicationSources {

    private ApplicationSources() {
    }

    /**
     * Reads {@code locator}. {@code cache} receives a public clone and is not the improvement
     * workspace. A local directory is not copied.
     */
    public static ApplicationRead read(ApplicationLocator locator, Path cache) {
        return read(locator, cache, ApplicationSources::shallowClone);
    }

    /** Reads {@code locator}, cloning a public URL with {@code clone}. */
    static ApplicationRead read(ApplicationLocator locator, Path cache, Clone clone) {
        if (locator == null || locator.missing()) {
            return waiting("No application was named");
        }
        if (locator.restricted()) {
            return waiting("A private repository is not cloned");
        }
        if (locator.publicRemote()) {
            Path dest = cache.resolve(safe(locator.value()));
            if (!Files.isDirectory(dest)) {
                String cloned = clone.copy(locator.value(), dest);
                if (cloned != null) {
                    return waiting(cloned);
                }
            }
            return survey(dest);
        }
        Path directory = Path.of(locator.value());
        if (!Files.isDirectory(directory)) {
            return waiting("The application directory is not there");
        }
        return survey(directory);
    }

    /**
     * Shallow-clones {@code url} into {@code dest} with no token in the environment. Returns a
     * reason when git refuses, or null when the clone is there.
     */
    static String shallowClone(String url, Path dest) {
        try {
            Files.createDirectories(dest.getParent());
        }
        catch (IOException ex) {
            return "The application cache could not be created";
        }
        ProcessBuilder builder = new ProcessBuilder("git", "-c", "credential.helper=", "clone", "--depth", "1", "--",
                url, dest.toString());
        builder.environment().remove("GITHUB_TOKEN");
        builder.environment().remove("GH_TOKEN");
        builder.environment().put("GIT_TERMINAL_PROMPT", "0");
        builder.redirectErrorStream(true);
        return launch(builder, dest);
    }

    /** Runs a clone command. A missing program is the same failure as a clone git refuses. */
    static String launch(ProcessBuilder builder, Path dest) {
        try {
            Process process = builder.start();
            process.getInputStream().readAllBytes();
            if (process.waitFor() != 0 || !Files.isDirectory(dest)) {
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

    /** The reader a run uses. Clones land in the process temp directory, not the improvement workspace. */
    public static ApplicationReader reader() {
        Path cache = Path.of(System.getProperty("java.io.tmpdir"), "factory-application-sources");
        return locator -> read(ApplicationLocator.parse(locator), cache);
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
}
