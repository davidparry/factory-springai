package com.davidparry.factory.adapter.pass;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.davidparry.factory.domain.design.TechnicalDesignDocument;

/**
 * Writes a technical design document into the surveyed application's {@code design} directory.
 * The survey itself stays read-only; this is the one file the technical design step adds, and only
 * when the design adds behavior the survey does not already contain.
 */
public final class DesignDocuments {

    private DesignDocuments() {
    }

    /** Writes {@code text} to {@code design/technical-design.md} under {@code root}. */
    public static void write(Path root, String text) throws IOException {
        Path directory = root.normalize();
        Path file = directory.resolve(TechnicalDesignDocument.FILE).normalize();
        if (!file.startsWith(directory)) {
            throw new IOException("the technical design document leaves the application");
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
