package com.davidparry.factory.specmcp.project.runner;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.davidparry.factory.specmcp.project.Unit;

/**
 * A client's build in a hardened container: {@code docker run --rm} with no network on a test run, a
 * non-root user, CPU, memory and PID limits, dropped capabilities and no new privileges. Only the
 * checkout is mounted. Dependencies live in {@code .spec/deps} of that checkout, filled with the network
 * while the build files still match the last fetch, and read offline after that, so a later run cannot
 * write a shared host cache. The fetch uses the verification lifecycle when that command is given, so a
 * later offline {@code verify} or {@code check} finds the package plugins. Maven still runs tests and
 * ignores their failures, so Surefire providers land in the cache and a RED fetch still succeeds.
 */
final class Sandbox {

    static final String MAVEN_IMAGE = "maven:3.9.11-eclipse-temurin-25";

    static final String GRADLE_IMAGE = "gradle:9.1.0-jdk25";

    static final String CACHE = ".spec/deps";

    static final String STAMP = CACHE + "/stamp";

    private static final Set<String> SKIP = Set.of("target", "build", ".git", ".spec", "node_modules", ".gradle");

    private static final Set<String> BUILD = Set.of("pom.xml", "mvnw", "maven-wrapper.properties", "build.gradle",
            "build.gradle.kts", "settings.gradle", "settings.gradle.kts", "gradle.properties", "gradlew",
            "gradle-wrapper.properties", "libs.versions.toml");

    private Sandbox() {
    }

    /** A name no other run of this server uses. */
    static String name() {
        return "factory-spec-" + UUID.randomUUID();
    }

    /** The image that carries the JDK and the build tool of {@code unit}. */
    static String image(Unit unit) {
        return "gradle".equals(unit.ecosystem().id()) ? GRADLE_IMAGE : MAVEN_IMAGE;
    }

    /** The host user the container writes the checkout as. */
    static String user(Path root) throws IOException {
        return Files.getAttribute(root, "unix:uid") + ":" + Files.getAttribute(root, "unix:gid");
    }

    /**
     * {@code docker run} of {@code script} in {@code work} of the checkout at {@code root}. {@code network}
     * is true only for the dependency fetch.
     */
    static List<String> launch(Path docker, Path root, Path work, String script, String image, boolean network,
            String name, String user) {
        Path relative = root.relativize(work);
        String workdir = relative.toString().isEmpty() ? "/work" : "/work/" + relative;
        List<String> command = new ArrayList<>();
        command.add(docker.toString());
        command.add("run");
        command.add("--rm");
        command.add("--name");
        command.add(name);
        command.add("--network");
        command.add(network ? "bridge" : "none");
        command.add("--user");
        command.add(user);
        command.add("--cpus");
        command.add("2");
        command.add("--memory");
        command.add("2g");
        command.add("--pids-limit");
        command.add("256");
        command.add("--cap-drop");
        command.add("ALL");
        command.add("--security-opt");
        command.add("no-new-privileges");
        command.add("--tmpfs");
        command.add("/tmp:rw,exec,nosuid,size=256m");
        command.add("-v");
        command.add(root + ":/work");
        command.add("-w");
        command.add(workdir);
        command.add("-e");
        command.add("HOME=/work/" + CACHE + "/home");
        command.add("-e");
        command.add("GRADLE_USER_HOME=/work/" + CACHE + "/gradle");
        command.add("--entrypoint");
        command.add("/bin/sh");
        command.add(image);
        command.add("-c");
        command.add(script);
        return command;
    }

    /** Stops the named container. */
    static List<String> kill(Path docker, String name) {
        return List.of(docker.toString(), "kill", name);
    }

    /**
     * The fetch: create the cache, resolve the build with the network, then record {@code stamp}.
     * A Maven verification command ignores test failures so RED does not fail the fetch.
     */
    static String fetch(Unit unit, List<String> shown, String stamp) {
        return prepare() + " && " + String.join(" ", fetchCommand(unit, shown)) + " && printf '%s\\n' '" + stamp
                + "' > /work/" + STAMP;
    }

    /** The offline test or verification command. */
    static String offline(Unit unit, List<String> shown) {
        return prepare() + " && " + String.join(" ", offlineCommand(unit, shown));
    }

    /** Whether the cache stamp still matches the build files of {@code root}. */
    static boolean cached(Path root, String stamp) {
        try {
            return stamp.equals(Files.readString(root.resolve(STAMP)).strip());
        }
        catch (IOException ex) {
            return false;
        }
    }

    /** A hash of the build files that decide which dependencies a run needs. */
    static String stamp(Path root) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                    return SKIP.contains(dir.getFileName().toString()) && !dir.equals(root)
                            ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                    if (BUILD.contains(file.getFileName().toString())) {
                        digest.update(root.relativize(file).toString().getBytes());
                        digest.update(Files.readAllBytes(file));
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            return HexFormat.of().formatHex(digest.digest());
        }
        catch (IOException | NoSuchAlgorithmException ex) {
            return "";
        }
    }

    private static String prepare() {
        return "mkdir -p /work/" + CACHE + "/home /work/" + CACHE + "/m2 /work/" + CACHE + "/gradle";
    }

    private static List<String> fetchCommand(Unit unit, List<String> shown) {
        List<String> command = inside(shown);
        if ("gradle".equals(unit.ecosystem().id())) {
            shown.stream().skip(1).filter(part -> !Set.of("clean", "test", "check", "--continue", "--no-build-cache")
                    .contains(part)).forEach(command::add);
            if (shown.contains("check")) {
                command.add("check");
                command.add("-x");
                command.add("test");
            }
            else {
                command.add("testClasses");
            }
            return command;
        }
        command.add("-Dmaven.repo.local=/work/" + CACHE + "/m2");
        if (shown.contains("verify")) {
            command.add("-Dmaven.test.failure.ignore=true");
        }
        command.addAll(shown.subList(1, shown.size()));
        return command;
    }

    private static List<String> offlineCommand(Unit unit, List<String> shown) {
        List<String> command = inside(shown);
        if ("gradle".equals(unit.ecosystem().id())) {
            command.addAll(shown.subList(1, shown.size()));
            command.add("--offline");
            return command;
        }
        command.add("-o");
        command.add("-Dmaven.repo.local=/work/" + CACHE + "/m2");
        command.addAll(shown.subList(1, shown.size()));
        return command;
    }

    private static List<String> inside(List<String> shown) {
        String launcher = Path.of(shown.getFirst()).getFileName().toString();
        List<String> command = new ArrayList<>();
        command.add("mvnw".equals(launcher) || "gradlew".equals(launcher) ? "./" + launcher : launcher);
        return command;
    }

}
