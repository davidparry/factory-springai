package com.davidparry.factory.e2e;

import java.nio.file.Files;
import java.nio.file.Path;

/** The repository's own files, such as {@code ops/}, which sits above the module directory Maven runs the tests from. */
final class RepositoryFiles {

    private RepositoryFiles() {
    }

    /** {@code relative} under the nearest directory, at or above the working directory, that has it. */
    static Path find(String relative) {
        Path start = Path.of("").toAbsolutePath();
        for (Path directory = start; directory != null; directory = directory.getParent()) {
            Path candidate = directory.resolve(relative);
            if (Files.exists(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("No " + relative + " at or above " + start);
    }
}
