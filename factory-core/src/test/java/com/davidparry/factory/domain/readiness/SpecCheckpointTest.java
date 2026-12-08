package com.davidparry.factory.domain.readiness;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.readiness.SpecCheckpoint.Point;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpecCheckpointTest {

    @Test
    void aCatalogFileBecomesNumberedLinesAndACommitOnTheFactoryBranch() throws Exception {
        Path checkout = Files.createTempDirectory("spec-checkout");
        git(checkout, "init");
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        Files.createDirectories(catalog.getParent());
        Files.writeString(catalog, """
                {"requirements":[{"type":"ask_requirement","acceptanceCriteria":["Given the ask, when it is checked, then it is refused"]},{"acceptanceCriteria":["AC-1: already written","the name is replaced",""]}]}
                """);

        assertThat(SpecCheckpoint.lines(catalog)).containsExactly("AC-1: already written", "AC-2: the name is replaced");
        assertThat(SpecCheckpoint.lines(checkout.resolve("missing.json"))).isEmpty();

        String hash = SpecCheckpoint.hash(Files.readAllBytes(catalog));
        Point point = SpecCheckpoint.commit(checkout, catalog, "https://github.com/davidparry/petstore-factory",
                "1de6bcdb-0467-41ae-83b3-8edde109bb7c", 1, hash);

        assertThat(point.branch()).isEqualTo("factory/1de6bcdb-0467-41ae-83b3-8edde109bb7c");
        assertThat(point.version()).isEqualTo("1");
        assertThat(point.contentHash()).isEqualTo(hash);
        assertThat(point.commit()).hasSize(40);
        assertThat(SpecCheckpoint.parse(SpecCheckpoint.text(point))).isEqualTo(point);

        Point again = SpecCheckpoint.commit(checkout, catalog, "https://github.com/davidparry/petstore-factory",
                "1de6bcdb-0467-41ae-83b3-8edde109bb7c", 1, hash);
        assertThat(again.commit()).isEqualTo(point.commit());
    }

    @Test
    void aCheckoutThatIsNotARepositoryAndARecordMissingAFieldAreRefused() throws Exception {
        Path directory = Files.createTempDirectory("not-a-repo");
        assertThatThrownBy(() -> SpecCheckpoint.commit(directory, directory, "https://github.com/acme/widget", "work",
                1, "abc")).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> SpecCheckpoint.parse("checkout: /tmp\n")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("catalog");

        Path unreadable = Files.createTempFile("catalog", ".json");
        Files.writeString(unreadable, "{}");
        Files.setPosixFilePermissions(unreadable, java.util.Set.of());
        try {
            assertThatThrownBy(() -> SpecCheckpoint.lines(unreadable)).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Could not read");
        }
        finally {
            Files.setPosixFilePermissions(unreadable, java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE));
        }
    }

    @Test
    void aCommitTheRepositoryRefusesIsReported() throws Exception {
        Path checkout = Files.createTempDirectory("spec-gpg");
        git(checkout, "init");
        git(checkout, "config", "commit.gpgsign", "true");
        Files.writeString(checkout.resolve("note.txt"), "sign this");
        Path catalog = checkout.resolve("requirements.json");
        Files.writeString(catalog, "{}");

        assertThatThrownBy(() -> SpecCheckpoint.commit(checkout, catalog, "https://github.com/acme/widget", "work", 1,
                "abc")).isInstanceOf(IllegalStateException.class).hasMessageContaining("commit");
    }

    @Test
    void anInterruptedCheckoutIsRefused() throws Exception {
        Path directory = Files.createTempDirectory("interrupted");
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> SpecCheckpoint.commit(directory, directory, "https://github.com/acme/widget",
                    "work", 1, "abc")).isInstanceOf(IllegalStateException.class).hasMessageContaining("interrupted");
        }
        finally {
            Thread.interrupted();
        }
    }

    @Test
    void aLineWithoutAColonIsSkippedAndABlankFieldIsRefused() {
        String text = SpecCheckpoint.text(new SpecCheckpoint.Point("/w", "/w/requirements/requirements.json",
                "https://github.com/acme/widget", "abc", "factory/work", "1", "deadbeef"));

        assertThat(SpecCheckpoint.parse("a line that records nothing\n" + text).commit()).isEqualTo("deadbeef");
        assertThatThrownBy(() -> SpecCheckpoint.parse(text.replace("commit: deadbeef", "commit:    ")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("A spec record needs commit");
    }

    @Test
    void aCheckoutDirectoryThatIsNotThereCannotRunGit() {
        Path missing = Path.of(System.getProperty("java.io.tmpdir"), "no-checkout-" + UUID.randomUUID());

        assertThatThrownBy(() -> SpecCheckpoint.commit(missing, missing.resolve("requirements.json"),
                "https://github.com/acme/widget", "work", 1, "abc")).isInstanceOf(IllegalStateException.class)
                .hasMessage("Could not run git");
    }

    private static void git(Path directory, String... args) throws Exception {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        Process process = new ProcessBuilder(command).directory(directory.toFile()).start();
        assertThat(process.waitFor()).isZero();
    }
}
