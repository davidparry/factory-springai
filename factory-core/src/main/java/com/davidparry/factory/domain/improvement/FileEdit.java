package com.davidparry.factory.domain.improvement;

import java.util.Objects;

/**
 * One file a judgment proposes to write. The path is relative to the repository root and the
 * content is the whole file.
 */
public record FileEdit(String path, String content) {

    public FileEdit {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(content, "content");
        if (path.isBlank()) {
            throw new IllegalArgumentException("A file edit needs a path");
        }
    }
}
