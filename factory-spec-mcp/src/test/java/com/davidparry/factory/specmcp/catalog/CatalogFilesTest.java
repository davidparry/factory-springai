package com.davidparry.factory.specmcp.catalog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogFilesTest {

    @TempDir
    Path dir;

    Path root;

    CatalogFiles files;

    @BeforeEach
    void project() throws IOException {
        this.root = this.dir.toRealPath();
        Files.createDirectories(this.root.resolve("requirements"));
        this.files = new CatalogFiles(this.root);
    }

    private void spec(String path, String content) throws IOException {
        Path file = this.root.resolve("requirements").resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    @Test
    void theIncludeTreeLoadsDepthFirstInListedOrder() throws IOException {
        spec("requirements.json", "{\"project\": \"shop\", \"includes\": [\"teams/a.json\", \"c.json\"]}");
        spec("teams/a.json", "{\"includes\": [\"../b.json\"]}");
        spec("b.json", "{}");
        spec("c.json", "{}");
        assertThat(this.files.load().files()).extracting(SpecFile::path)
            .containsExactly("requirements.json", "teams/a.json", "b.json", "c.json");
    }

    @Test
    void aFileIncludedTwiceIsRefused() throws IOException {
        spec("requirements.json", "{\"includes\": [\"a.json\", \"a.json\"]}");
        spec("a.json", "{}");
        assertThatThrownBy(this.files::load).isInstanceOf(SpecException.class)
            .hasMessage("spec: a.json is included more than once - include every spec file exactly once");
    }

    @Test
    void anIncludeThatEscapesTheSpecDirectoryIsRefused() throws IOException {
        spec("requirements.json", "{\"includes\": [\"../secrets.json\"]}");
        assertThatThrownBy(this.files::load).isInstanceOf(SpecException.class)
            .hasMessage("spec: include \"../secrets.json\" in requirements.json escapes the spec directory");
    }

    @Test
    void aMissingOrUnreadableFileIsRefusedWithWhy() throws IOException {
        assertThatThrownBy(this.files::load).isInstanceOf(SpecException.class)
            .hasMessage("spec: requirements.json is not readable - No such file or directory (os error 2)");
        assertThat(this.files.readable("requirements.json")).isFalse();
        spec("broken.json", "");
        Files.write(this.root.resolve("requirements/broken.json"), new byte[] { (byte) 0xC3, (byte) 0x28 });
        assertThatThrownBy(() -> this.files.readRaw("broken.json"))
            .hasMessage("spec: broken.json is not readable - stream did not contain valid UTF-8");
        Files.createDirectories(this.root.resolve("requirements/folder.json"));
        assertThatThrownBy(() -> this.files.readRaw("folder.json")).hasMessageStartingWith("spec: folder.json is not readable - ");
        spec("locked.json", "{}");
        Path locked = this.root.resolve("requirements/locked.json");
        Files.setPosixFilePermissions(locked, Set.of());
        try {
            assertThatThrownBy(() -> this.files.readRaw("locked.json"))
                .hasMessage("spec: locked.json is not readable - Permission denied (os error 13)");
        }
        finally {
            Files.setPosixFilePermissions(locked, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        }
    }

    @Test
    void aSpecFileIsNamedEitherWay() {
        assertThat(CatalogFiles.catalogRelative("requirements/payments.json")).isEqualTo("payments.json");
        assertThat(CatalogFiles.catalogRelative("payments.json")).isEqualTo("payments.json");
        assertThat(CatalogFiles.projectPath("payments.json")).isEqualTo("requirements/payments.json");
    }

    @Test
    void aWriteLandsWholeAndLeavesNoScratchFileBehind() throws IOException {
        this.files.write("requirements/teams/new.json", "{}\n");
        assertThat(this.files.readRaw("teams/new.json")).isEqualTo("{}\n");
        assertThat(this.files.readable("teams/new.json")).isTrue();
        try (Stream<Path> left = Files.list(this.root.resolve("requirements/teams"))) {
            assertThat(left).extracting(path -> path.getFileName().toString()).containsExactly("new.json");
        }
    }

    @Test
    void aWriteOutsideTheProjectIsRefused() {
        assertThatThrownBy(() -> this.files.write("../escape.json", "{}")).isInstanceOf(SpecException.class)
            .hasMessage("../escape.json: resolves outside the project root.");
    }

    @Test
    void aWriteWhoseDirectoryCannotBeMadeIsRefused() throws IOException {
        Files.writeString(this.root.resolve("requirements/blocker"), "");
        assertThatThrownBy(() -> this.files.write("requirements/blocker/child.json", "{}"))
            .isInstanceOf(SpecException.class)
            .hasMessageStartingWith("requirements/blocker/child.json: directory not creatable - ");
    }

    @Test
    void aWriteIntoADirectoryThatRefusesItIsRefused() throws IOException {
        Path requirements = this.root.resolve("requirements");
        Set<PosixFilePermission> writable = Files.getPosixFilePermissions(requirements);
        Files.setPosixFilePermissions(requirements, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_EXECUTE));
        try {
            assertThatThrownBy(() -> this.files.write("requirements/requirements.json", "{}"))
                .isInstanceOf(SpecException.class)
                .hasMessage("requirements/requirements.json: not writable - permission denied - Permission denied (os error 13)");
        }
        finally {
            Files.setPosixFilePermissions(requirements, writable);
        }
    }

    @Test
    void aWriteThatCannotReplaceItsTargetRemovesTheScratchFile() throws IOException {
        Files.createDirectories(this.root.resolve("requirements/taken.json"));
        Files.writeString(this.root.resolve("requirements/taken.json/inside"), "");
        assertThatThrownBy(() -> this.files.write("requirements/taken.json", "{}"))
            .isInstanceOf(SpecException.class)
            .hasMessageStartingWith("requirements/taken.json: not replaceable - ")
            .hasMessageNotContaining("permission denied");
        try (Stream<Path> left = Files.list(this.root.resolve("requirements"))) {
            assertThat(left).extracting(path -> path.getFileName().toString()).containsExactly("taken.json");
        }
    }
}
