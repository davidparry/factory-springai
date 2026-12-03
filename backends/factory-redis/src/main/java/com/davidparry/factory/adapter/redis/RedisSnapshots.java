package com.davidparry.factory.adapter.redis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.agent.spi.persistence.StoredSnapshotMetadata;

import com.davidparry.factory.adapter.memory.SnapshotFields;
import com.davidparry.factory.adapter.memory.SnapshotIndex;

/**
 * Embabel process snapshots in Redis: each process's newest snapshot is one hash under the process's
 * hash tag, written by a script only while its version is still the one expected. Two sets index
 * them, the children of each parent and the processes that are waiting; they are written after
 * the snapshot, so a reader checks each against the snapshot it names.
 */
public final class RedisSnapshots implements AgentProcessSnapshotStore, SnapshotIndex {

    /** ARGV: the expected version, empty for none, then field and value pairs. Replies the stored version, or -1. */
    private static final RedisScript<Long> SAVE = RedisScript.of("""
            local current = redis.call('HGET', KEYS[1], 'version')
            if ARGV[1] == '' then
                if current then
                    return -1
                end
            elseif current ~= ARGV[1] then
                return -1
            end
            redis.call('DEL', KEYS[1])
            for i = 2, #ARGV, 2 do
                redis.call('HSET', KEYS[1], ARGV[i], ARGV[i + 1])
            end
            return tonumber(redis.call('HGET', KEYS[1], 'version'))
            """, Long.class);

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    public RedisSnapshots(StringRedisTemplate redis, String keyPrefix) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
    }

    @Override
    public StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion) {
        Objects.requireNonNull(snapshot, "snapshot");
        List<String> args = new ArrayList<>();
        args.add(expectedVersion == null ? "" : expectedVersion.toString());
        SnapshotFields.write(snapshot).forEach((field, value) -> {
            args.add(field);
            args.add(value);
        });
        Long stored = this.redis.execute(SAVE, List.of(latest(snapshot.getProcessId())), args.toArray());
        if (stored == null || stored < 0) {
            throw new AgentProcessPersistenceException("Cannot save snapshot for process [" + snapshot.getProcessId()
                    + "]: expected version [" + expectedVersion + "] is not the stored one", null);
        }
        if (snapshot.getParentId() != null) {
            this.redis.opsForSet().add(children(snapshot.getParentId()), snapshot.getProcessId());
        }
        if (snapshot.getStatus() == AgentProcessStatusCode.WAITING) {
            this.redis.opsForSet().add(waitingKey(), snapshot.getProcessId());
        }
        else {
            this.redis.opsForSet().remove(waitingKey(), snapshot.getProcessId());
        }
        return new StoredSnapshotMetadata(snapshot.getProcessId(), snapshot.getVersion(), snapshot.getUpdatedAt());
    }

    @Override
    public SerializedAgentProcessSnapshot findLatestByProcessId(String processId) {
        Map<Object, Object> fields = this.redis.opsForHash().entries(latest(processId));
        if (fields.isEmpty()) {
            return null;
        }
        Map<String, Object> named = new LinkedHashMap<>();
        fields.forEach((field, value) -> named.put(field.toString(), value));
        return SnapshotFields.read(named);
    }

    @Override
    public List<SerializedAgentProcessSnapshot> findByParentId(String parentId) {
        return members(children(parentId)).stream()
            .map(this::findLatestByProcessId)
            .filter(Objects::nonNull)
            .filter(snapshot -> parentId.equals(snapshot.getParentId()))
            .toList();
    }

    @Override
    public void delete(String processId) {
        Object parent = this.redis.opsForHash().get(latest(processId), SnapshotFields.PARENT_ID);
        this.redis.delete(latest(processId));
        this.redis.opsForSet().remove(waitingKey(), processId);
        if (parent != null) {
            this.redis.opsForSet().remove(children(parent.toString()), processId);
        }
    }

    @Override
    public List<String> waiting() {
        return members(waitingKey()).stream()
            .filter(id -> AgentProcessStatusCode.WAITING.name()
                .equals(this.redis.opsForHash().get(latest(id), SnapshotFields.STATUS)))
            .sorted()
            .toList();
    }

    private List<String> members(String key) {
        Set<String> members = this.redis.opsForSet().members(key);
        return members == null ? List.of() : List.copyOf(members);
    }

    private String latest(String processId) {
        return this.keys.tagged("snapshot", processId, "latest");
    }

    private String children(String parentId) {
        return this.keys.tagged("snapshot", parentId, "children");
    }

    private String waitingKey() {
        return this.keys.shared("snapshot", "waiting");
    }
}
