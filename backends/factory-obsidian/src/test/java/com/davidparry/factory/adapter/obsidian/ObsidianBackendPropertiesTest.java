package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ObsidianBackendPropertiesTest {

    private static final Path VAULT = Path.of("/vaults/work");

    private final ObsidianBackendProperties properties = new ObsidianBackendProperties();

    @Test
    void theFactoryKeepsItsNotesInAFolderOfTheVault() {
        this.properties.setVault(VAULT);

        assertThat(this.properties.getFolder()).isEqualTo("factory");
        assertThat(this.properties.notesFolder()).isEqualTo(VAULT.resolve("factory"));
        this.properties.setFolder(" memory/factory ");
        assertThat(this.properties.notesFolder()).isEqualTo(VAULT.resolve("memory/factory"));
        this.properties.setFolder("a/../b");
        assertThat(this.properties.notesFolder()).isEqualTo(VAULT.resolve("b"));
        assertThat(this.properties.getVault()).isEqualTo(VAULT);
    }

    @Test
    void withoutAVaultTheSettingIsNamed() {
        assertThatIllegalStateException().isThrownBy(this.properties::notesFolder)
            .withMessageContaining("factory.obsidian.vault")
            .withMessageContaining("FACTORY_OBSIDIAN_VAULT");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void aBlankFolderIsRefused(String folder) {
        this.properties.setVault(VAULT);
        this.properties.setFolder(folder);

        assertThatIllegalStateException().isThrownBy(this.properties::notesFolder)
            .withMessageContaining("factory.obsidian.folder is blank");
    }

    @ParameterizedTest
    @ValueSource(strings = { "/etc", "..", "../outside", "a/../../outside" })
    void aFolderOutsideTheVaultIsRefused(String folder) {
        this.properties.setVault(VAULT);
        this.properties.setFolder(folder);

        assertThatIllegalStateException().isThrownBy(this.properties::notesFolder)
            .withMessage("factory.obsidian.folder must name a folder inside the vault");
    }
}
