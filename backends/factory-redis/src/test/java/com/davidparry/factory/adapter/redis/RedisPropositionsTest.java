package com.davidparry.factory.adapter.redis;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.adapter.longterm.PropositionCodec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The replies a template gives inside a pipeline or a transaction, where Redis answers nothing yet,
 * and the partial replies of a context the index still names.
 */
class RedisPropositionsTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    private static final String INDEX = "factory:propositions:index";

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final HashOperations<String, Object, Object> hash = mock(HashOperations.class);

    private final RedisPropositions propositions = new RedisPropositions(this.redis, "factory", null);

    RedisPropositionsTest() {
        doReturn(this.hash).when(this.redis).opsForHash();
        when(this.hash.get(INDEX, "p-1")).thenReturn("billing");
    }

    @Test
    void aPropositionItsContextNoLongerHoldsIsNotFound() {
        assertThat(this.propositions.findById("p-1")).isNull();
        reply(List.of());
        assertThat(this.propositions.findById("p-1")).isNull();
        reply(Arrays.asList(null, null));
        assertThat(this.propositions.findById("p-1")).isNull();
    }

    @Test
    void aPropositionKeptWithoutAnEmbeddingIsFound() {
        reply(List.of(PropositionCodec.write(proposition())));
        assertThat(this.propositions.findById("p-1")).extracting(Proposition::getId, Proposition::getText)
                .containsExactly("p-1", "Invoices carry tax.");
        reply(Arrays.asList(PropositionCodec.write(proposition()), null));
        assertThat(this.propositions.findById("p-1").getId()).isEqualTo("p-1");
    }

    @Test
    void aContextIsWhateverDocumentsRedisRepliesFor() {
        assertThat(this.propositions.findByContextIdValue("billing")).isEmpty();
        reply(List.of());
        assertThat(this.propositions.findByContextIdValue("billing")).isEmpty();
        reply(List.of(List.of("p-1", PropositionCodec.write(proposition()))));
        assertThat(this.propositions.findByContextIdValue("billing")).extracting(Proposition::getId)
                .containsExactly("p-1");
        reply(List.of("not a hash", "nor this"));
        assertThat(this.propositions.findByContextIdValue("billing")).isEmpty();
    }

    @Test
    void aPropositionRedisDoesNotSayItRemovedIsNotDeletedButLeavesTheIndex() {
        assertThat(this.propositions.delete("p-1")).isFalse();
        verify(this.hash).delete(INDEX, "p-1");
    }

    private void reply(List<?> reply) {
        doReturn(reply).when(this.redis).execute(any(RedisScript.class), anyList(), any(Object[].class));
    }

    private static Proposition proposition() {
        return Proposition.create("p-1", "billing", "Invoices carry tax.", List.of(), 0.9, 0.0, 0.5, "test",
                List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(), NOW,
                NOW, false);
    }
}
