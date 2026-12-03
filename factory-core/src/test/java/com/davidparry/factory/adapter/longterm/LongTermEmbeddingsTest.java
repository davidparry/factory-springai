package com.davidparry.factory.adapter.longterm;

import java.util.Iterator;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.embabel.agent.api.common.Ai;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.common.ai.model.DefaultModelSelectionCriteria;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.ModelProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The embedding model long-term memory gets from Embabel, and the {@code Ai} its DICE components call. */
class LongTermEmbeddingsTest {

    @Test
    void memoryEmbedsWithEmbabelsDefaultEmbeddingModel() {
        EmbeddingService service = embeddings(false);
        ModelProvider models = mock(ModelProvider.class);
        when(models.getEmbeddingService(DefaultModelSelectionCriteria.INSTANCE)).thenReturn(service);

        assertThat(LongTermEmbeddings.of(models).service()).isSameAs(service);
    }

    @Test
    void withoutAReadyEmbeddingModelMemorySearchMatchesWords() {
        EmbeddingService keyless = embeddings(true);
        ModelProvider awaiting = mock(ModelProvider.class);
        when(awaiting.getEmbeddingService(DefaultModelSelectionCriteria.INSTANCE)).thenReturn(keyless);
        ModelProvider none = mock(ModelProvider.class);
        when(none.getEmbeddingService(DefaultModelSelectionCriteria.INSTANCE))
                .thenThrow(new IllegalStateException("No embedding model"));

        assertThat(LongTermEmbeddings.of(awaiting).service()).isNull();
        assertThat(LongTermEmbeddings.of(none).service()).isNull();
    }

    @Test
    void everyCallGoesToAFreshAi() {
        Ai first = mock(Ai.class);
        Ai second = mock(Ai.class);
        EmbeddingService service = embeddings(false);
        PromptRunner runner = mock(PromptRunner.class);
        LlmOptions revision = LlmOptions.withLlmForRole(LongTermLearning.ROLE);
        when(first.withEmbeddingService(DefaultModelSelectionCriteria.INSTANCE)).thenReturn(service);
        when(second.withLlm(revision)).thenReturn(runner);
        Iterator<Ai> ais = List.of(first, second).iterator();
        FreshAi fresh = new FreshAi(ais::next);

        assertThat(fresh.withEmbeddingService(DefaultModelSelectionCriteria.INSTANCE)).isSameAs(service);
        assertThat(fresh.withLlm(revision)).isSameAs(runner);
    }

    private static EmbeddingService embeddings(boolean awaitingKey) {
        EmbeddingService service = mock(EmbeddingService.class);
        when(service.getAwaitingProviderKey()).thenReturn(awaitingKey);
        when(service.getName()).thenReturn("all-minilm-l6-v2");
        return service;
    }
}
