package com.davidparry.factory.specmcp.project;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Where a command a build needs is installed: on the {@code PATH} a run gets, or in the {@code bin} of the
 * JDK its {@code JAVA_HOME} names. Only an executable regular file counts, and nothing is started to find it.
 */
public final class ToolPath {

    private final List<Path> directories = new ArrayList<>();

    public ToolPath(Map<String, String> environment) {
        for (String entry : environment.getOrDefault("PATH", "").split(File.pathSeparator)) {
            if (!entry.isBlank()) {
                this.directories.add(Path.of(entry));
            }
        }
        Optional.ofNullable(environment.get("JAVA_HOME")).map(home -> Path.of(home, "bin")).ifPresent(this.directories::add);
    }

    /** The executable {@code name}, the first one found. */
    public Optional<Path> find(String name) {
        return this.directories.stream().map(directory -> directory.resolve(name)).filter(ToolPath::executable)
            .findFirst();
    }

    /** Whether {@code file} is a regular file this process may execute. */
    static boolean executable(Path file) {
        return Files.isRegularFile(file) && Files.isExecutable(file);
    }
}
