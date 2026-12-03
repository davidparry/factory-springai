package com.davidparry.factory.adapter.jdbc;

import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.embabel.agent.core.AgentProcessStatusCode;

import com.davidparry.factory.adapter.memory.SnapshotIndex;

/** Reads the waiting processes off the {@code agent_process_snapshots} table Embabel's jdbc store writes. */
public final class JdbcSnapshotIndex implements SnapshotIndex {

    private final JdbcClient jdbc;

    public JdbcSnapshotIndex(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<String> waiting() {
        return this.jdbc.sql("SELECT process_id FROM agent_process_snapshots WHERE status = :status ORDER BY process_id")
            .param("status", AgentProcessStatusCode.WAITING.name())
            .query(String.class)
            .list();
    }
}
