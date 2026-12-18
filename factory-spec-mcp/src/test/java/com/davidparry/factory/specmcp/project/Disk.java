package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

/** A project directory the project layer's tests build file by file. */
final class Disk {

    final Path root;

    Disk(Path dir) {
        try {
            this.root = dir.toRealPath();
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    Disk file(String path, String content) {
        try {
            Path file = this.root.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return this;
    }

    Disk executable(String path, String content) {
        file(path, content);
        return mode(path, "rwxr-xr-x");
    }

    Disk mode(String path, String permissions) {
        try {
            Files.setPosixFilePermissions(this.root.resolve(path), PosixFilePermissions.fromString(permissions));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return this;
    }

    Disk dir(String path) {
        try {
            Files.createDirectories(this.root.resolve(path));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return this;
    }

    Disk link(String path, String target) {
        try {
            Path link = this.root.resolve(path);
            Files.createDirectories(link.getParent());
            Files.createSymbolicLink(link, this.root.resolve(target));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return this;
    }

    ProjectTree tree() {
        return new ProjectTree(this.root, ProjectTree.Limits.DEFAULT);
    }

    ProjectTree tree(ProjectTree.Limits limits) {
        return new ProjectTree(this.root, limits);
    }
}
