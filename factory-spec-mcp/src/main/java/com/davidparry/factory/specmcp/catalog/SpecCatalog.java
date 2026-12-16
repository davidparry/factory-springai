package com.davidparry.factory.specmcp.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The whole spec tree: the root document first, then every included file depth-first in listed order.
 * Each document keeps its path, so a write goes back to the file a requirement actually lives in.
 */
public final class SpecCatalog {

    /** The root document's name. Every path in a catalog is relative to the directory it lives in. */
    public static final String ROOT = "requirements.json";

    private final List<SpecFile> files;

    public SpecCatalog(List<SpecFile> files) {
        this.files = List.copyOf(files);
    }

    public SpecFile root() {
        return this.files.getFirst();
    }

    public List<SpecFile> files() {
        return this.files;
    }

    /**
     * The catalog as one document: the root's project and description, and every file's requirements
     * in catalog order, a file's own before those of the files it includes. The requirements are copies.
     */
    public Spec merged() {
        Spec merged = new Spec();
        merged.project = root().spec().project;
        merged.description = root().spec().description;
        for (SpecFile file : this.files) {
            file.spec().requirements.forEach(requirement -> merged.requirements.add(requirement.copy()));
        }
        return merged;
    }

    /** The path of the file declaring {@code id}. */
    public Optional<String> sourceOf(String id) {
        return this.files.stream().filter(file -> file.spec().requirements.stream().anyMatch(r -> r.id.equals(id)))
            .map(SpecFile::path).findFirst();
    }

    public Optional<SpecFile> file(String path) {
        return this.files.stream().filter(file -> file.path().equals(path)).findFirst();
    }

    /** The file that includes {@code path}; empty for the root, which nothing includes. */
    public Optional<String> parentOf(String path) {
        return this.files.stream()
            .filter(file -> file.spec().includes.stream()
                .anyMatch(include -> resolveInclude(parentDir(file.path()), include).filter(path::equals).isPresent()))
            .map(SpecFile::path).findFirst();
    }

    /** A copy that shares nothing with this one, for a mutation to change. */
    public SpecCatalog copy() {
        return new SpecCatalog(this.files.stream().map(SpecFile::copy).toList());
    }

    /** The directory part of a catalog path, empty for a file beside the root. */
    public static String parentDir(String path) {
        int cut = path.lastIndexOf('/');
        return cut < 0 ? "" : path.substring(0, cut);
    }

    /**
     * {@code include} resolved against the directory of the file declaring it, by its text: {@code .}
     * stays, {@code ..} goes up. Empty when the path leaves the root document's directory, or names it.
     */
    public static Optional<String> resolveInclude(String dir, String include) {
        List<String> parts = new ArrayList<>(dir.isEmpty() ? List.of() : List.of(dir.split("/", -1)));
        for (String part : include.split("/", -1)) {
            switch (part) {
                case "", "." -> {
                }
                case ".." -> {
                    if (parts.isEmpty()) {
                        return Optional.empty();
                    }
                    parts.removeLast();
                }
                default -> parts.add(part);
            }
        }
        return parts.isEmpty() ? Optional.empty() : Optional.of(String.join("/", parts));
    }
}
