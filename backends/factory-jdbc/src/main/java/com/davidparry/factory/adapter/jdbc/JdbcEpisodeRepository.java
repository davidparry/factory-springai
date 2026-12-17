package com.davidparry.factory.adapter.jdbc;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Postgres episodes: one row each in {@code episode}, keyed by the episode's id, so recording one
 * again inserts nothing. A query reads one partition through the index on its tenant, factory,
 * project, agent, contract version and end.
 */
public final class JdbcEpisodeRepository implements EpisodeRepository {

    private final JdbcClient jdbc;

    private final JsonMapper json;

    private final RowMapper<Episode> row = (rs, i) -> new Episode(
            new MemoryScope(rs.getString("tenant"), rs.getString("factory"), rs.getString("project"),
                    rs.getString("repository")),
            new AgentId(rs.getString("agent")), rs.getInt("contract_version"), new WorkId(rs.getString("work_id")),
            new StepKey(rs.getString("step")), rs.getInt("first_attempt"), rs.getInt("last_attempt"),
            EpisodeOutcome.valueOf(rs.getString("outcome")), rs.getString("failure_class"),
            evidence(rs.getString("evidence")), rs.getString("summary"), rs.getString("lesson"),
            contexts(rs.getString("contexts")), rs.getTimestamp("ended_at").toInstant());

    public JdbcEpisodeRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.json = Objects.requireNonNull(json, "json");
    }

    @Override
    public boolean record(Episode episode) {
        Objects.requireNonNull(episode, "episode");
        try {
            return this.jdbc.sql("""
                    INSERT INTO episode (id, tenant, factory, project, repository, agent, contract_version, work_id,
                    step, first_attempt, last_attempt, outcome, failure_class, evidence, summary, lesson, contexts,
                    ended_at)
                    VALUES (:id, :tenant, :factory, :project, :repository, :agent, :version, :work, :step, :first,
                    :last, :outcome, :failure, :evidence, :summary, :lesson, :contexts, :ended)
                    ON CONFLICT (id) DO NOTHING
                    """)
                    .param("id", episode.id())
                    .param("tenant", episode.scope().tenant())
                    .param("factory", episode.scope().factory())
                    .param("project", episode.scope().project())
                    .param("repository", episode.scope().repository())
                    .param("agent", episode.agent().value())
                    .param("version", episode.contractVersion())
                    .param("work", episode.work().value())
                    .param("step", episode.step().value())
                    .param("first", episode.firstAttempt())
                    .param("last", episode.lastAttempt())
                    .param("outcome", episode.outcome().name())
                    .param("failure", episode.failureClass())
                    .param("evidence", this.json.writeValueAsString(episode.evidence()))
                    .param("summary", episode.summary())
                    .param("lesson", episode.lesson())
                    .param("contexts", this.json.writeValueAsString(episode.contexts().stream().map(ContextId::value)
                            .toList()))
                    .param("ended", Timestamp.from(episode.endedAt()))
                    .update() == 1;
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("The episode of step '%s' of work '%s' could not be written"
                    .formatted(episode.step().value(), episode.work().value()), ex);
        }
    }

    @Override
    public List<Episode> query(EpisodeQuery query) {
        Objects.requireNonNull(query, "query");
        try {
            return this.jdbc.sql("""
                    SELECT tenant, factory, project, repository, agent, contract_version, work_id, step,
                    first_attempt, last_attempt, outcome, failure_class, evidence, summary, lesson, contexts, ended_at
                    FROM episode
                    WHERE tenant = :tenant AND factory = :factory AND project = :project AND agent = :agent
                    AND contract_version = :version
                    ORDER BY ended_at DESC, id COLLATE "C"
                    LIMIT :limit
                    """)
                    .param("tenant", query.scope().tenant())
                    .param("factory", query.scope().factory())
                    .param("project", query.scope().project())
                    .param("agent", query.agent().value())
                    .param("version", query.contractVersion())
                    .param("limit", query.limit())
                    .query(this.row)
                    .list();
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "The episodes of agent '%s' could not be read".formatted(query.agent().value()), ex);
        }
    }

    private List<Long> evidence(String text) {
        List<Long> sequences = new ArrayList<>();
        for (JsonNode node : this.json.readTree(text)) {
            sequences.add(node.asLong());
        }
        return sequences;
    }

    private List<ContextId> contexts(String text) {
        List<ContextId> contexts = new ArrayList<>();
        for (JsonNode node : this.json.readTree(text)) {
            contexts.add(new ContextId(node.asString()));
        }
        return contexts;
    }
}
