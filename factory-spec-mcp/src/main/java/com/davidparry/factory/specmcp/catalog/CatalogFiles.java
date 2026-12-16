package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The requirements catalog of one project on disk: {@code requirements/requirements.json} and every file it
 * includes, read fresh on each call so the spec someone just saved is the spec that is read. A write lands
 * whole or not at all, by a scratch file renamed over the target, so a reader never sees half a file.
 */
public final class CatalogFiles {

    /** The directory of the root document, relative to the project root. */
    public static final String SPEC_DIR = "requirements";

    private static final String PREFIX = SPEC_DIR + "/";

    private static final AtomicLong WRITES = new AtomicLong();

    private final Path root;

    /** The catalog of the project at {@code root}, a real path. */
    public CatalogFiles(Path root) {
        this.root = root;
    }

    /** A catalog path as the project sees it: {@code payments.json} is {@code requirements/payments.json}. */
    public static String projectPath(String catalogPath) {
        return PREFIX + catalogPath;
    }

    /** A spec file named either way, as a catalog path: without a leading {@code requirements/}. */
    public static String catalogRelative(String file) {
        return file.startsWith(PREFIX) ? file.substring(PREFIX.length()) : file;
    }

    /** The whole include tree, depth-first in listed order from the root document. */
    public SpecCatalog load() {
        List<SpecFile> files = new ArrayList<>();
        walk(SpecCatalog.ROOT, new HashSet<>(), files);
        return new SpecCatalog(files);
    }

    private void walk(String path, Set<String> visited, List<SpecFile> files) {
        if (!visited.add(path)) {
            throw new SpecException(
                    "spec: " + path + " is included more than once - include every spec file exactly once");
        }
        Spec spec = SpecJson.read(readRaw(path), path);
        files.add(new SpecFile(path, spec));
        String dir = SpecCatalog.parentDir(path);
        for (String include : spec.includes) {
            String child = SpecCatalog.resolveInclude(dir, include).orElseThrow(() -> new SpecException(
                    "spec: include \"" + include + "\" in " + path + " escapes the spec directory"));
            walk(child, visited, files);
        }
    }

    /** The text of the catalog file at {@code catalogPath}. */
    public String readRaw(String catalogPath) {
        try {
            return Files.readString(this.root.resolve(SPEC_DIR).resolve(catalogPath));
        }
        catch (IOException ex) {
            throw new SpecException("spec: " + catalogPath + " is not readable - " + ProjectPaths.reason(ex));
        }
    }

    /** Whether the catalog file at {@code catalogPath} can be read. */
    public boolean readable(String catalogPath) {
        try {
            readRaw(catalogPath);
            return true;
        }
        catch (SpecException ex) {
            return false;
        }
    }

    /** Write {@code content} to {@code path}, relative to the project root, whole or not at all. */
    public void write(String path, String content) {
        Path target = ProjectPaths.confine(this.root, path)
            .orElseThrow(() -> new SpecException(path + ": resolves outside the project root."));
        try {
            Files.createDirectories(target.getParent());
        }
        catch (IOException ex) {
            throw failed(path, "directory not creatable", ex);
        }
        Path scratch = target.resolveSibling(
                "." + target.getFileName() + "." + ProcessHandle.current().pid() + "." + WRITES.getAndIncrement()
                        + ".writing");
        try {
            Files.writeString(scratch, content);
        }
        catch (IOException ex) {
            throw failed(path, "not writable", ex);
        }
        try {
            Files.move(scratch, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException ex) {
            scratch.toFile().delete();
            throw failed(path, "not replaceable", ex);
        }
    }

    private static SpecException failed(String path, String doing, IOException ex) {
        String reason = ProjectPaths.reason(ex);
        return new SpecException(path + ": " + doing + " - "
                + (ex instanceof AccessDeniedException ? "permission denied - " + reason : reason));
    }
}
