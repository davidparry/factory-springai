package com.davidparry.factory.adapter.longterm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.embabel.common.ai.model.DefaultModelSelectionCriteria;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.ai.model.ModelProvider;

/**
 * What long-term memory embeds propositions with: the embedding model Embabel names as its default,
 * {@code embabel.models.default-embedding-model}. Without one, memory search matches words only.
 */
public final class LongTermEmbeddings {

    private static final Logger log = LoggerFactory.getLogger(LongTermEmbeddings.class);

    private final EmbeddingService service;

    private LongTermEmbeddings(EmbeddingService service) {
        this.service = service;
    }

    /** Embabel's default embedding model, or none when it has none ready. */
    public static LongTermEmbeddings of(ModelProvider models) {
        try {
            EmbeddingService service = models.getEmbeddingService(DefaultModelSelectionCriteria.INSTANCE);
            if (!service.getAwaitingProviderKey()) {
                log.info("Long-term memory embeds with {}", service.getName());
                return new LongTermEmbeddings(service);
            }
        }
        catch (RuntimeException ex) {
            log.debug("No default embedding model", ex);
        }
        log.info("Long-term memory has no embedding model; memory search matches words only");
        return none();
    }

    public static LongTermEmbeddings none() {
        return new LongTermEmbeddings(null);
    }

    public static LongTermEmbeddings with(EmbeddingService service) {
        return new LongTermEmbeddings(service);
    }

    /** The embedding service, or {@code null} when there is none. */
    public EmbeddingService service() {
        return this.service;
    }
}
