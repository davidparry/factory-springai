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

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ObsidianVaultTest {

    private static final String SAFE = "[a-z0-9][a-z0-9_-]*";

    @TempDir
    Path root;

    @ParameterizedTest
    @ValueSource(strings = { "billing", "a", "w-17_draft", "0123456789abcdefghijklmnopqrstuvwxyz0123456789abcdefghijklmnopqr" })
    void aContextIdThatIsAlreadyAPlainFolderNameIsUsedAsItIs(String id) {
        assertThat(ObsidianVault.folderName(new ContextId(id))).isEqualTo(id);
    }

    @ParameterizedTest
    @ValueSource(strings = { "product:billing", "Billing", "con", "COM1", "lpt9", "aux", "nul", "prn", "-leading",
            "with space", "../escape", "a/b\\c", "0123456789abcdefghijklmnopqrstuvwxyz0123456789abcdefghijklmnopqrs" })
    void anyOtherIdBecomesASlugAndAHashOfIt(String id) {
        String folder = ObsidianVault.folderName(new ContextId(id));

        assertThat(folder).matches(SAFE + "-[0-9a-f]{8}").isNotEqualTo(id).hasSizeLessThanOrEqualTo(48 + 9);
    }

    @Test
    void theSlugKeepsTheIdReadable() {
        assertThat(ObsidianVault.folderName(new ContextId("product:billing"))).startsWith("product-billing-");
        assertThat(ObsidianVault.folderName(new ContextId("日本語"))).matches("context-[0-9a-f]{8}");
        assertThat(ObsidianVault.folderName(new ContextId("A".repeat(200)))).matches("a{48}-[0-9a-f]{8}");
        assertThat(ObsidianVault.folderName(new ContextId("a".repeat(47) + ":b"))).matches("a{47}-[0-9a-f]{8}");
    }

    @Test
    void idsThatSlugAlikeStillGetFoldersOfTheirOwn() {
        assertThat(ObsidianVault.folderName(new ContextId("product:billing")))
            .isNotEqualTo(ObsidianVault.folderName(new ContextId("product/billing")))
            .isNotEqualTo(ObsidianVault.folderName(new ContextId("Product:Billing")));
        assertThat(ObsidianVault.folderName(new ContextId("Billing"))).isNotEqualTo("billing");
    }

    @Test
    void theCounterIsEmptyUntilWrittenAndWhenItHoldsNoPositiveNumber() throws IOException {
        ObsidianVault vault = opened();
        Path counter = vault.folder().resolve(".factory/next-id");

        assertThat(vault.nextId()).isEmpty();
        vault.nextId(12);
        assertThat(vault.nextId()).hasValue(12);
        assertThat(counter).hasContent("12");
        for (String content : new String[] { "garbage", "0", "-5", "" }) {
            Files.writeString(counter, content);
            assertThat(vault.nextId()).as(content).isEmpty();
        }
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
    void contextFoldersAreTheVisibleFoldersButTheEpisodes() throws IOException {
        ObsidianVault vault = opened();
        Files.createDirectories(vault.folder().resolve("search"));
        Files.createDirectories(vault.folder().resolve("billing"));
        Files.createDirectories(vault.folder().resolve(".obsidian"));
        Files.createDirectories(vault.episodeFolder(AgentId.READINESS));
        Files.writeString(vault.folder().resolve("stray.md"), "not in a context folder");

        assertThat(vault.contextFolders()).containsExactly(vault.folder().resolve("billing"),
                vault.folder().resolve("search"));
    }

    @Test
    void anAgentsEpisodesHaveAFolderNamedAsAContextsIs() {
        ObsidianVault vault = new ObsidianVault(this.root.resolve("factory"));

        assertThat(vault.episodeFolder(AgentId.READINESS)).isEqualTo(vault.folder().resolve("_episodes/readiness"));
        assertThat(vault.episodeFolder(AgentId.DESIGN_TASK_PLAN).getFileName().toString())
                .matches("design-task-plan-[0-9a-f]{8}");
        assertThat(vault.episodeFolder(new AgentId("日本語")).getFileName().toString()).matches("agent-[0-9a-f]{8}");
        assertThat(ObsidianVault.folderName(new ContextId("_episodes"))).isNotEqualTo(ObsidianVault.EPISODES);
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
    void accessTimesLiveInTheFactorysOwnFolder() {
        ObsidianVault vault = new ObsidianVault(this.root.resolve("vault/factory"));

        assertThat(vault.accessFile(vault.folder().resolve("billing")))
            .isEqualTo(vault.folder().resolve(".factory/accessed/billing.json"));
        assertThat(vault.contextFolder(new ContextId("billing"))).isEqualTo(vault.folder().resolve("billing"));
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
