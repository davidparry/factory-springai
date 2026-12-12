package com.davidparry.factory.domain.readiness;

import java.util.Objects;

/**
 * One file that counts toward an area's source fingerprint: its path relative to the checkout,
 * using {@code /}, the SHA-256 of its bytes, and the public type it declares when one was found
 * in its opening lines. {@code typeName} is empty when the file declares none.
 */
public record SourceFile(String path, String blobHash, String typeName) {

    public SourceFile {
        Objects.requireNonNull(path, "path");
        if (path.isBlank() || path.startsWith("/") || path.contains("..")) {
            throw new IllegalArgumentException("A source file path stays inside the checkout, not " + path);
        }
        Objects.requireNonNull(blobHash, "blobHash");
        if (blobHash.isBlank()) {
            throw new IllegalArgumentException("A source file needs its blob hash");
        }
        typeName = typeName == null ? "" : typeName.strip();
    }
}
