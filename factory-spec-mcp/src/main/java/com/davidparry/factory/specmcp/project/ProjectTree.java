package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.davidparry.factory.specmcp.catalog.ProjectPaths;

/**
 * The files of one project as the inspector reads them: directories to a fixed depth, the files in one
 * directory, a file's text, and the source files under a directory. Build output, dependencies and hidden
 * directories are never walked and a symbolic link is never followed, so a listing stays inside the
 * project; every path is relative to the root, {@code .} being the root itself. Reading stops at the
 * {@link Limits}, so a large repository inspects about as fast as a small one.
 */
final class ProjectTree {

    private static final Set<String> SKIPPED = Set.of("target", "build", "node_modules", "bin", "obj", "out",
            "dist", "vendor", "venv", "__pycache__");

    /** How deep, how many directories, how many sources, and how large a file the tree reads. */
    record Limits(int depth, int directories, int sources, long fileBytes) {

        static final Limits DEFAULT = new Limits(4, 2000, 2000, 1 << 20);
    }

    private final Path root;

    private final Limits limits;

    ProjectTree(Path root, Limits limits) {
        this.root = root;
        this.limits = limits;
    }

    Path root() {
        return this.root;
    }

    /** {@code name} in {@code dir}, both relative to the root; {@code .} names {@code dir} itself. */
    static String join(String dir, String name) {
        if (".".equals(name)) {
            return dir;
        }
        return ".".equals(dir) ? name : dir + "/" + name;
    }

    /** Whether the file name {@code name} matches {@code glob}, where {@code *} matches any run of characters. */
    static boolean matches(String glob, String name) {
        return name.matches(Arrays.stream(glob.split("\\*", -1)).map(Pattern::quote).collect(Collectors.joining(".*")));
    }

    /** Every directory down to the depth limit, the root first, then breadth first in name order. */
    List<String> directories() {
        List<String> found = new ArrayList<>(List.of("."));
        for (int i = 0; i < found.size(); i++) {
            String dir = found.get(i);
            if (depth(dir) < this.limits.depth()) {
                for (Path entry : entries(dir)) {
                    if (found.size() < this.limits.directories() && walkable(entry)) {
                        found.add(join(dir, entry.getFileName().toString()));
                    }
                }
            }
        }
        return found;
    }

    /** The names of the regular files directly in {@code dir}, in name order. */
    List<String> files(String dir) {
        return entries(dir).stream().filter(entry -> Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS))
            .map(entry -> entry.getFileName().toString()).toList();
    }

    /** Whether {@code path} is a regular file inside the root. */
    boolean isFile(String path) {
        return ProjectPaths.confine(this.root, path).filter(Files::isRegularFile).isPresent();
    }

    /** Whether {@code path} is a directory inside the root. */
    boolean isDirectory(String path) {
        return ProjectPaths.confine(this.root, path).filter(Files::isDirectory).isPresent();
    }

    /** The text of {@code path}; empty when it is not a readable file inside the root, or is over the size limit. */
    Optional<String> read(String path) {
        return ProjectPaths.confine(this.root, path).filter(Files::isRegularFile)
            .filter(file -> file.toFile().length() <= this.limits.fileBytes()).flatMap(ProjectTree::text);
    }

    /** The files under {@code dir} whose names end with one of {@code extensions}, in path order, up to the source limit. */
    List<String> sources(String dir, Collection<String> extensions) {
        List<String> found = new ArrayList<>();
        if (isDirectory(dir)) {
            collect(dir, extensions, found);
        }
        return found;
    }

    private void collect(String dir, Collection<String> extensions, List<String> found) {
        for (Path entry : entries(dir)) {
            if (found.size() >= this.limits.sources()) {
                return;
            }
            String path = join(dir, entry.getFileName().toString());
            if (walkable(entry)) {
                collect(path, extensions, found);
            }
            else if (extensions.stream().anyMatch(path::endsWith)
                    && Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                found.add(path);
            }
        }
    }

    private List<Path> entries(String dir) {
        List<Path> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(this.root.resolve(dir))) {
            stream.forEach(entries::add);
        }
        catch (IOException ex) {
            // A directory that cannot be listed holds nothing the inspector can read.
        }
        entries.sort(Comparator.comparing(entry -> entry.getFileName().toString()));
        return entries;
    }

    private static boolean walkable(Path entry) {
        String name = entry.getFileName().toString();
        return Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS) && !name.startsWith(".") && !SKIPPED.contains(name);
    }

    private static int depth(String dir) {
        return ".".equals(dir) ? 0 : dir.split("/").length;
    }

    private static Optional<String> text(Path file) {
        try {
            return Optional.of(Files.readString(file, StandardCharsets.UTF_8));
        }
        catch (IOException ex) {
            return Optional.empty();
        }
    }
}
