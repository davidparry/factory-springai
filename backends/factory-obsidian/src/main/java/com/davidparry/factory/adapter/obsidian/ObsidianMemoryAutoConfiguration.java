package com.davidparry.factory.adapter.obsidian;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * Long-term memory's DICE propositions in an Obsidian vault when that part's backend is
 * {@code obsidian}, in the folder {@code factory.obsidian.vault} and {@code factory.obsidian.folder}
 * name, embedded with Embabel's default embedding model. An {@link ObsidianVaultCheck} also reports
 * at startup what the vault holds.
 */
@AutoConfiguration
@ConditionalOnBackend("obsidian")
@EnableConfigurationProperties(ObsidianBackendProperties.class)
public class ObsidianMemoryAutoConfiguration {

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "obsidian")
    ObsidianPropositions obsidianPropositions(ObsidianBackendProperties properties, LongTermEmbeddings embeddings,
            Clock clock) {
        return new ObsidianPropositions(properties.notesFolder(), embeddings.service(), clock);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "obsidian")
    ObsidianVaultCheck obsidianVaultCheck(ObsidianPropositions propositions) {
        return new ObsidianVaultCheck(propositions);
    }
}
