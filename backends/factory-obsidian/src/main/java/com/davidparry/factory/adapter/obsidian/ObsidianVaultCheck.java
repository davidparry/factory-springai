package com.davidparry.factory.adapter.obsidian;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

/**
 * Logs once the application is ready where long-term memory is kept and how many notes and contexts
 * the factory's folder holds, warning about notes skipped as unreadable and about a folder the
 * factory cannot read or write. The check runs off the startup thread, so a large vault does not
 * hold up startup.
 */
public final class ObsidianVaultCheck implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger log = LoggerFactory.getLogger(ObsidianVaultCheck.class);

    private final ObsidianPropositionRepository repository;

    public ObsidianVaultCheck(ObsidianPropositionRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        Thread.ofVirtual().name("factory-obsidian-vault-check").start(this::check);
    }

    /** What the vault holds, as also logged; null when it could not be read, which is logged as a warning. */
    ObsidianPropositionRepository.Survey check() {
        ObsidianPropositionRepository.Survey survey;
        try {
            survey = this.repository.survey();
        }
        catch (Exception ex) {
            log.warn("Could not read the Obsidian vault folder {}, so long-term memory cannot be kept there: {}",
                    this.repository.folder(), ex.toString());
            return null;
        }
        log.info("Long-term memory is kept in the Obsidian vault folder {}: {} notes in {} contexts", survey.folder(),
                survey.notes(), survey.contexts());
        if (survey.unreadable() > 0) {
            log.warn("Skipped unreadable notes in {}: {}; the warnings before this one name them", survey.folder(),
                    survey.unreadable());
        }
        if (!survey.writable()) {
            log.warn("The Obsidian vault folder {} is not writable, so long-term memory cannot be saved",
                    survey.folder());
        }
        return survey;
    }
}
