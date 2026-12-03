package com.davidparry.factory.adapter.redis;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The replies a template gives inside a pipeline or a transaction, where Redis answers nothing yet. */
class RedisSnapshotsTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final SetOperations<String, String> sets = mock(SetOperations.class);

    private final RedisSnapshots snapshots = new RedisSnapshots(this.redis, "factory");

    @Test
    void aSnapshotWhoseSaveRedisDoesNotConfirmIsNotSaved() {
        SerializedAgentProcessSnapshot snapshot = new SerializedAgentProcessSnapshot("work-1", "parent-1",
                "factory-pass", AgentProcessStatusCode.WAITING, 1, MediaType.APPLICATION_JSON, "{}".getBytes(), NOW,
                NOW, Map.of());

        assertThatThrownBy(() -> this.snapshots.save(snapshot, null))
                .isInstanceOf(AgentProcessPersistenceException.class).hasMessageContaining("[work-1]");
        verify(this.redis, never()).opsForSet();
    }

    @Test
    void aSetRedisCannotListHasNoMembers() {
        doReturn(this.sets).when(this.redis).opsForSet();
        when(this.sets.members(anyString())).thenReturn(null);

        assertThat(this.snapshots.findByParentId("parent-1")).isEmpty();
        assertThat(this.snapshots.waiting()).isEmpty();
    }
}
