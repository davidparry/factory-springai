package com.davidparry.factory.adapter.obsidian;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * Long-term memory in an Obsidian vault when that part's backend is {@code obsidian}, in the folder
 * {@code factory.obsidian.vault} and {@code factory.obsidian.folder} name. An
 * {@link ObsidianVaultCheck} also reports at startup what the vault holds.
 */
@AutoConfiguration
@ConditionalOnBackend("obsidian")
@EnableConfigurationProperties(ObsidianBackendProperties.class)
public class ObsidianMemoryAutoConfiguration {

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "obsidian")
    ObsidianPropositionRepository obsidianPropositionRepository(ObsidianBackendProperties properties) {
        return new ObsidianPropositionRepository(properties.notesFolder());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "obsidian")
    ObsidianVaultCheck obsidianVaultCheck(ObsidianPropositionRepository repository) {
        return new ObsidianVaultCheck(repository);
    }
}
