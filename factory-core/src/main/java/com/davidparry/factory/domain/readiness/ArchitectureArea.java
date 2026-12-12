package com.davidparry.factory.domain.readiness;

import java.util.Objects;

/**
 * One piece of a repository a later agent can ask for: a build module, a source root, or a
 * directory split out of a module whose excerpt would not fit. {@code sourceHash} is the SHA-256
 * of that area's files, so a later run refreshes only an area whose files changed.
 */
public record ArchitectureArea(String id, String line, String sourceHash) {

    public ArchitectureArea {
        Objects.requireNonNull(id, "id");
        if (id.isBlank() || id.indexOf('#') >= 0 || id.indexOf('\t') >= 0) {
            throw new IllegalArgumentException("An area id cannot be blank or contain '#' or a tab");
        }
        Objects.requireNonNull(line, "line");
        if (line.isBlank() || line.indexOf('\t') >= 0) {
            throw new IllegalArgumentException("An area line cannot be blank or contain a tab");
        }
        Objects.requireNonNull(sourceHash, "sourceHash");
        if (sourceHash.isBlank()) {
            throw new IllegalArgumentException("An area needs its source hash");
        }
    }
}
