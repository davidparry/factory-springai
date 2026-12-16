package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectPathsTest {

    @TempDir
    Path dir;

    Path root;

    @BeforeEach
    void root() throws IOException {
        this.root = Files.createDirectories(this.dir.resolve("project")).toRealPath();
    }

    @Test
    void aPathThatStaysUnderTheRootIsHeldThereEvenBeforeItExists() {
        assertThat(ProjectPaths.confine(this.root, "requirements/new/payments.json"))
            .contains(this.root.resolve("requirements/new/payments.json"));
    }

    @Test
    void aPathThatClimbsOutIsRefused() {
        assertThat(ProjectPaths.confine(this.root, "../outside.json")).isEmpty();
        assertThat(ProjectPaths.confine(this.root, this.dir.resolve("outside.json").toString())).isEmpty();
    }

    @Test
    void aSymbolicLinkThatPointsOutIsRefused() throws IOException {
        Path outside = Files.createDirectories(this.dir.resolve("outside"));
        Files.createSymbolicLink(this.root.resolve("requirements"), outside);
        assertThat(ProjectPaths.confine(this.root, "requirements/payments.json")).isEmpty();
    }

    @Test
    void aDanglingSymbolicLinkIsRefused() throws IOException {
        Files.createSymbolicLink(this.root.resolve("gone.json"), this.dir.resolve("missing.json"));
        assertThat(ProjectPaths.confine(this.root, "gone.json")).isEmpty();
    }

    @Test
    void aFailureIsGivenInTheWordsTheCatalogHasAlwaysUsed() {
        assertThat(ProjectPaths.reason(new NoSuchFileException("x"))).isEqualTo("No such file or directory (os error 2)");
        assertThat(ProjectPaths.reason(new AccessDeniedException("x"))).isEqualTo("Permission denied (os error 13)");
        assertThat(ProjectPaths.reason(new MalformedInputException(1))).isEqualTo("stream did not contain valid UTF-8");
        assertThat(ProjectPaths.reason(new IOException("Is a directory"))).isEqualTo("Is a directory");
    }
}
