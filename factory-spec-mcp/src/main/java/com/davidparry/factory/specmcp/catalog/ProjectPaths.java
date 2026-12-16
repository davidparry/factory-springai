package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Paths a caller names, held inside the project root. A path reaches the server from a model's tool call as
 * often as from a person, so an absolute path, a {@code ..} that climbs out, and a symbolic link that points
 * out are all refused the same way: as if the file were not there.
 */
public final class ProjectPaths {

    private ProjectPaths() {
    }

    /**
     * {@code relative} under {@code root}, a real path, when it stays there: by its text, and once every
     * symbolic link along the part that exists is followed. Empty otherwise.
     */
    public static Optional<Path> confine(Path root, String relative) {
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            return Optional.empty();
        }
        Path existing = target;
        while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
            existing = existing.getParent();
        }
        return real(existing).filter(real -> real.startsWith(root)).map(real -> target);
    }

    /** The real path of {@code path}, empty when it cannot be resolved. */
    static Optional<Path> real(Path path) {
        try {
            return Optional.of(path.toRealPath());
        }
        catch (IOException ex) {
            return Optional.empty();
        }
    }

    /** Why an IO operation failed, in the words the catalog's errors have always used. */
    public static String reason(IOException ex) {
        if (ex instanceof NoSuchFileException) {
            return "No such file or directory (os error 2)";
        }
        if (ex instanceof AccessDeniedException) {
            return "Permission denied (os error 13)";
        }
        if (ex instanceof CharacterCodingException) {
            return "stream did not contain valid UTF-8";
        }
        return String.valueOf(ex.getMessage());
    }
}
