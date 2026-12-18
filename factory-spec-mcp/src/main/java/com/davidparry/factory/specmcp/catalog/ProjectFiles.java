package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Any file of one project a tool reads or writes: a catalog file, a build file, a test source, the phase
 * log. Every path is relative to the project root and held inside it, and a write lands whole or not at
 * all, by a scratch file renamed over the target, so a reader never sees half a file.
 */
public final class ProjectFiles {

    private static final AtomicLong WRITES = new AtomicLong();

    private final Path root;

    /** The files of the project at {@code root}, a real path. */
    public ProjectFiles(Path root) {
        this.root = root;
    }

    /** Whether {@code path} is a regular file inside the root. */
    public boolean exists(String path) {
        return ProjectPaths.confine(this.root, path).filter(Files::isRegularFile).isPresent();
    }

    /** The text of {@code path}, empty when there is no such file inside the root. */
    public Optional<String> read(String path) {
        Optional<Path> file = ProjectPaths.confine(this.root, path).filter(Files::isRegularFile);
        if (file.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readString(file.get()));
        }
        catch (IOException ex) {
            throw failed(path, "not readable", ex);
        }
    }

    /** Write {@code content} to {@code path}, whole or not at all. */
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
