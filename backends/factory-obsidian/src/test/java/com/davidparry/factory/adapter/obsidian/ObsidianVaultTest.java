package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ObsidianVaultTest {

    private static final String SAFE = "[a-z0-9][a-z0-9_-]*";

    @TempDir
    Path root;

    @ParameterizedTest
    @ValueSource(strings = { "billing", "a", "w-17_draft", "3f6c1d2e-0000-4000-8000-00000000002a",
            "0123456789abcdefghijklmnopqrstuvwxyz0123456789abcdefghijklmnopqr" })
    void anIdThatIsAlreadyAPlainFileNameIsUsedAsItIs(String id) {
        assertThat(ObsidianVault.fileName(id)).isEqualTo(id);
    }

    @ParameterizedTest
    @ValueSource(strings = { "product:billing", "Billing", "con", "COM1", "lpt9", "aux", "nul", "prn", "-leading",
            "with space", "../escape", "a/b\\c", "0123456789abcdefghijklmnopqrstuvwxyz0123456789abcdefghijklmnopqrs" })
    void anyOtherIdBecomesASlugAndAHashOfIt(String id) {
        String name = ObsidianVault.fileName(id);

        assertThat(name).matches(SAFE + "-[0-9a-f]{8}").isNotEqualTo(id).hasSizeLessThanOrEqualTo(48 + 9);
    }

    @Test
    void theSlugKeepsTheIdReadable() {
        assertThat(ObsidianVault.fileName("product:billing")).startsWith("product-billing-");
        assertThat(ObsidianVault.fileName("日本語")).matches("context-[0-9a-f]{8}");
        assertThat(ObsidianVault.fileName("A".repeat(200))).matches("a{48}-[0-9a-f]{8}");
        assertThat(ObsidianVault.fileName("a".repeat(47) + ":b")).matches("a{47}-[0-9a-f]{8}");
    }

    @Test
    void idsThatSlugAlikeStillGetNamesOfTheirOwn() {
        assertThat(ObsidianVault.fileName("product:billing")).isNotEqualTo(ObsidianVault.fileName("product/billing"))
            .isNotEqualTo(ObsidianVault.fileName("Product:Billing"));
        assertThat(ObsidianVault.fileName("Billing")).isNotEqualTo("billing");
    }

    @Test
    void aWriteReplacesTheFileWholeAndLeavesNoTemporaryFileBehind() throws IOException {
        ObsidianVault vault = opened();
        Path target = vault.folder().resolve("billing/1.md");

        vault.write(target, "first");
        vault.write(target, "second, longer than the first");

        assertThat(target).hasContent("second, longer than the first");
        assertThat(entries(target.getParent())).containsExactly(target);
    }

    @Test
    void aWriteThatCannotMoveIntoPlaceLeavesNoTemporaryFileBehind() throws IOException {
        ObsidianVault vault = opened();
        Path target = vault.folder().resolve("billing/1.md");
        Files.createDirectories(target.resolve("in-the-way"));

        assertThatExceptionOfType(IOException.class).isThrownBy(() -> vault.write(target, "note"));
        assertThat(entries(target.getParent())).containsExactly(target);
    }

    @Test
    void aDeleteSaysWhetherTheFileWasThere() throws IOException {
        ObsidianVault vault = opened();
        Path target = vault.folder().resolve("billing/1.md");
        vault.write(target, "note");

        assertThat(vault.delete(target)).isTrue();
        assertThat(vault.delete(target)).isFalse();
        assertThat(target).doesNotExist();
    }

    @Test
    void contextFoldersAreTheVisibleFolders() throws IOException {
        ObsidianVault vault = opened();
        Files.createDirectories(vault.folder().resolve("search"));
        Files.createDirectories(vault.folder().resolve("billing"));
        Files.createDirectories(vault.folder().resolve(".obsidian"));
        Files.writeString(vault.folder().resolve("stray.md"), "not in a context folder");

        assertThat(vault.contextFolders()).containsExactly(vault.folder().resolve("billing"),
                vault.folder().resolve("search"));
    }

    @Test
    void notesAreTheVisibleMarkdownFiles() throws IOException {
        ObsidianVault vault = opened();
        Path billing = vault.folder().resolve("billing");
        Files.createDirectories(billing.resolve("folder.md"));
        for (String name : new String[] { "2.md", "1.md", ".1.md.0f3c.tmp", ".hidden.md", "readme.txt" }) {
            Files.writeString(billing.resolve(name), "x");
        }

        assertThat(vault.notes(billing)).containsExactly(billing.resolve("1.md"), billing.resolve("2.md"));
        assertThat(vault.notes(vault.folder().resolve("missing"))).isEmpty();
    }

    @Test
    void exclusiveWorkReturnsItsResultAndReleasesTheLock() throws IOException {
        ObsidianVault vault = opened();
        ObsidianVault same = new ObsidianVault(this.root.resolve("vault/./factory"));

        assertThat(vault.exclusively(() -> "first")).isEqualTo("first");
        assertThat(same.exclusively(() -> "second")).isEqualTo("second");
        assertThatExceptionOfType(IOException.class).isThrownBy(() -> vault.exclusively(() -> {
            throw new IOException("failed inside");
        }));
        assertThat(vault.exclusively(() -> "after a failure")).isEqualTo("after a failure");
    }

    @Test
    void notesGoInTheirContextsFolderAndTheFactorysOwnFilesInAHiddenOne() {
        ObsidianVault vault = new ObsidianVault(this.root.resolve("vault/factory"));
        Path billing = vault.contextFolder("billing");

        assertThat(billing).isEqualTo(vault.folder().resolve("billing"));
        assertThat(vault.contextFolder("product:billing").getFileName())
            .hasToString(ObsidianVault.fileName("product:billing"));
        assertThat(vault.newNote(billing, "p-1")).isEqualTo(billing.resolve("p-1.md"));
        assertThat(vault.newNote(billing, "P 1")).isEqualTo(billing.resolve(ObsidianVault.fileName("P 1") + ".md"));
        assertThat(vault.accessFile(billing)).isEqualTo(vault.folder().resolve(".factory/accessed/billing.json"));
        assertThat(vault.embeddingFile(billing)).isEqualTo(vault.folder().resolve(".factory/embeddings/billing.json"));
    }

    @Test
    void aNewNoteNeverTakesTheNameOfAFileAlreadyThere() throws IOException {
        ObsidianVault vault = opened();
        Path billing = vault.contextFolder("billing");
        vault.write(billing.resolve("p-1.md"), "a note a person left");
        vault.write(billing.resolve("p-1-2.md"), "another");

        assertThat(vault.newNote(billing, "p-1")).isEqualTo(billing.resolve("p-1-3.md"));
    }

    private ObsidianVault opened() throws IOException {
        ObsidianVault vault = new ObsidianVault(this.root.resolve("vault/factory"));
        vault.open();
        return vault;
    }

    private static List<Path> entries(Path folder) throws IOException {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.toList();
        }
    }
}
