package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.obsidian.*}: the vault that holds long-term memory or episodes, and the factory's folder in it. */
@ConfigurationProperties("factory.obsidian")
public class ObsidianBackendProperties {

    /** The vault: any folder, which Obsidian opens with "Open folder as vault". Required once a part uses obsidian. */
    private Path vault;

    /** The folder inside the vault where the factory keeps its notes, so the rest of the vault stays the user's. */
    private String folder = "factory";

    public Path getVault() {
        return this.vault;
    }

    public void setVault(Path vault) {
        this.vault = vault;
    }

    public String getFolder() {
        return this.folder;
    }

    public void setFolder(String folder) {
        this.folder = folder;
    }

    /** The folder the factory writes to, inside the vault; refused when no vault is set. */
    Path notesFolder() {
        if (this.vault == null) {
            throw new IllegalStateException("factory.obsidian.vault names no folder; set it to the vault that holds "
                    + "long-term memory, for example with FACTORY_OBSIDIAN_VAULT");
        }
        if (this.folder == null || this.folder.isBlank()) {
            throw new IllegalStateException("factory.obsidian.folder is blank; name the folder inside the vault");
        }
        Path relative = Path.of(this.folder.strip()).normalize();
        if (relative.isAbsolute() || relative.startsWith("..")) {
            throw new IllegalStateException("factory.obsidian.folder must name a folder inside the vault");
        }
        return this.vault.resolve(relative);
    }
}
