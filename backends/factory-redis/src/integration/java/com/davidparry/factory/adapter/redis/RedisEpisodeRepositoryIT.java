package com.davidparry.factory.adapter.redis;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.contract.EpisodeRepositoryContract;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class RedisEpisodeRepositoryIT extends EpisodeRepositoryContract {

    private static final RedisKeys KEYS = new RedisKeys("factory");

    @Override
    protected EpisodeRepository newRepository() {
        RedisServer.flush();
        return new RedisEpisodeRepository(RedisServer.template(), "factory");
    }

    @Test
    void aPartitionsKeysShareItsHashTagSoAClusterKeepsThemInOneSlot() {
        Episode episode = new Episode(SCOPE, AGENT, 1, new WorkId("work-1"), new StepKey("readiness#1"), 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(2L), "#1 succeeded", null, List.of(), ENDED);
        newRepository().record(episode);
        String partition = MemoryDocuments.episodePartition(new EpisodeQuery(SCOPE, AGENT, 1, 1));

        assertThat(RedisServer.template().opsForHash().hasKey(KEYS.tagged("episodes", partition, "episodes"),
                episode.id())).isTrue();
        assertThat(RedisServer.template().opsForZSet().range(KEYS.tagged("episodes", partition, "recency"), 0, -1))
                .containsExactly(MemoryDocuments.recencyKey(episode));
    }
}
