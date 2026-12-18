package com.davidparry.factory.specmcp.features;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.davidparry.factory.specmcp.catalog.ProjectPaths;
import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.rules.Validator;

/**
 * The project's feature files: every {@code *.feature} under the root, outside build output, dependencies,
 * version control and hidden directories. A symbolic link is never followed, so a listing stays inside the
 * project; a path a caller names is held inside it too.
 */
public final class ProjectFeatures implements Validator.FeatureFiles {

    static final Set<String> SKIPPED = Set.of("target", "node_modules", "bin", "obj", ".git", ".spec");

    private final Path root;

    /** The feature files of the project at {@code root}, a real path. */
    public ProjectFeatures(Path root) {
        this.root = root;
    }

    /** Every feature file, in path order. */
    public List<FeatureSummary> list() {
        return files().stream().map(path -> parse(path).summary()).toList();
    }

    /** The path of every feature file relative to the root, in path order, none of them parsed. */
    public List<String> paths() {
        return files().stream().map(path -> this.root.relativize(path).toString()).toList();
    }

    /** Every step Cucumber would run for the feature file at {@code path}, relative to the project root. */
    public List<Gherkin.PickleStep> pickleSteps(String path) {
        if (!exists(path)) {
            throw new SpecException(path + ": no such feature file. Call feature list to see valid paths.");
        }
        Path file = this.root.resolve(path).normalize();
        try {
            return Gherkin.pickleSteps(path, Files.readString(file));
        }
        catch (IOException ex) {
            throw new SpecException(path + ": not readable - " + ProjectPaths.reason(ex));
        }
    }

    private List<Path> files() {
        List<Path> paths = new ArrayList<>();
        collect(this.root, paths);
        paths.sort(Comparator.comparing(path -> this.root.relativize(path).toString().replace('/', '\0')));
        return paths;
    }

    /** The feature file at {@code path}, relative to the project root. */
    public FeatureDoc read(String path) {
        if (!exists(path)) {
            throw new SpecException(path + ": no such feature file. Call feature list to see valid paths.");
        }
        return parse(this.root.resolve(path).normalize());
    }

    @Override
    public boolean exists(String path) {
        return ProjectPaths.confine(this.root, path).filter(Files::isRegularFile).isPresent();
    }

    /** Whether a scenario or the feature at {@code path} carries {@code tag}, read as Gherkin. */
    @Override
    public boolean hasTag(String path, String tag) {
        try {
            return read(path).allTags().contains(tag);
        }
        catch (SpecException ex) {
            return false;
        }
    }

    /** The same files, with a tag found anywhere in a file's text counting as carried. */
    public Validator.FeatureFiles textual() {
        return new Validator.FeatureFiles() {

            @Override
            public boolean exists(String path) {
                return ProjectFeatures.this.exists(path);
            }

            @Override
            public boolean hasTag(String path, String tag) {
                return ProjectPaths.confine(ProjectFeatures.this.root, path).map(file -> {
                    try {
                        return Files.readString(file).contains(tag);
                    }
                    catch (IOException ex) {
                        return false;
                    }
                }).orElse(false);
            }
        };
    }

    private FeatureDoc parse(Path file) {
        String relative = this.root.relativize(file).toString();
        try {
            return Gherkin.parse(relative, Files.readString(file));
        }
        catch (IOException ex) {
            throw new SpecException(relative + ": not readable - " + ProjectPaths.reason(ex));
        }
    }

    private static void collect(Path dir, List<Path> into) {
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(dir)) {
            for (Path entry : entries) {
                String name = entry.getFileName().toString();
                if (Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                    if (!SKIPPED.contains(name) && !name.startsWith(".")) {
                        collect(entry, into);
                    }
                }
                else if (name.endsWith(".feature") && Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                    into.add(entry);
                }
            }
        }
        catch (IOException ex) {
            // A directory that cannot be listed holds no feature file anyone can read.
        }
    }
}
