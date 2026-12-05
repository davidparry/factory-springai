package com.davidparry.factory.adapter.jdbc;

import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.PassView;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Postgres improvement store: one row per pass, its replay, and its judgments. A lease takes the
 * oldest pending pass with {@code FOR UPDATE SKIP LOCKED}, so a second instance skips a pass the
 * first still holds.
 */
public final class JdbcImprovementStore implements ImprovementStore {

    private final JdbcClient jdbc;

    private final TransactionTemplate transactions;

    public JdbcImprovementStore(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public UUID open(WorkId work, Instant now) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(now, "now");
        UUID id = UUID.randomUUID();
        try {
            this.jdbc.sql("""
                    INSERT INTO improvement_pass (id, work_id, state, opened_at)
                    VALUES (:id, :work, 'OPEN', :opened)
                    """)
                    .param("id", id)
                    .param("work", work.value())
                    .param("opened", Timestamp.from(now))
                    .update();
            return id;
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass for work '%s' could not be opened", work.value(), ex);
        }
    }

    @Override
    public void append(UUID passId, TurnDraft turn) {
        Objects.requireNonNull(turn, "turn");
        try {
            this.transactions.executeWithoutResult(status -> insertTurn(passId, turn.agent(), turn.attempt(),
                    turn.parentAgent(), turn.model(), turn.kind(), turn.payload()));
        }
        catch (IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw failed("Improvement pass %s could not record a turn", passId, ex);
        }
    }

    @Override
    public List<ReplayTurn> turns(UUID passId) {
        try {
            return this.jdbc.sql("""
                    SELECT sequence, agent, attempt, parent_agent, model, kind, payload
                    FROM improvement_turn WHERE pass_id = :pass ORDER BY sequence
                    """)
                    .param("pass", passId)
                    .query((rs, row) -> new ReplayTurn(rs.getLong("sequence"), rs.getString("agent"),
                            (Integer) rs.getObject("attempt"), rs.getString("parent_agent"), rs.getString("model"),
                            TurnKind.valueOf(rs.getString("kind")), rs.getString("payload")))
                    .list();
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not be read", passId, ex);
        }
    }

    @Override
    public void finish(UUID passId, RunStatus status, String metrics) {
        Objects.requireNonNull(status, "status");
        try {
            int updated = this.jdbc.sql("""
                    UPDATE improvement_pass SET status = :status, metrics = :metrics, state = 'PENDING',
                    leased_until = NULL WHERE id = :id AND state = 'OPEN'
                    """)
                    .param("status", status.name())
                    .param("metrics", metrics)
                    .param("id", passId)
                    .update();
            if (updated == 0) {
                throw new IllegalArgumentException("Pass " + passId + " is not open");
            }
        }
        catch (IllegalArgumentException ex) {
            throw ex;
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not be finished", passId, ex);
        }
    }

    @Override
    public void discard(UUID passId) {
        try {
            this.jdbc.sql("DELETE FROM improvement_pass WHERE id = :id AND state <> 'JUDGED'")
                    .param("id", passId)
                    .update();
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not be discarded", passId, ex);
        }
    }

    @Override
    public Optional<LeasedPass> lease(Instant now, Duration hold) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(hold, "hold");
        try {
            return this.jdbc.sql("""
                    WITH next AS (
                        SELECT id FROM improvement_pass
                        WHERE state = 'PENDING' AND (leased_until IS NULL OR leased_until < :now)
                        ORDER BY opened_at, id
                        FOR UPDATE SKIP LOCKED
                        LIMIT 1
                    )
                    UPDATE improvement_pass AS pass SET leased_until = :until
                    FROM next WHERE pass.id = next.id
                    RETURNING pass.id, pass.work_id, pass.status, pass.metrics
                    """)
                    .param("now", Timestamp.from(now))
                    .param("until", Timestamp.from(now.plus(hold)))
                    .query((rs, row) -> new LeasedPass(rs.getObject("id", UUID.class), new WorkId(rs.getString("work_id")),
                            status(rs.getString("status")), rs.getString("metrics")))
                    .optional();
        }
        catch (DataAccessException ex) {
            throw failed("An improvement pass could not be leased", "", ex);
        }
    }

    @Override
    public void release(UUID passId) {
        try {
            this.jdbc.sql("""
                    UPDATE improvement_pass SET leased_until = NULL
                    WHERE id = :id AND state = 'PENDING'
                    """)
                    .param("id", passId)
                    .update();
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not be released", passId, ex);
        }
    }

    @Override
    public void saveJudgment(UUID passId, Judgment judgment) {
        Objects.requireNonNull(judgment, "judgment");
        try {
            this.transactions.executeWithoutResult(status -> {
                requirePass(passId);
                this.jdbc.sql("DELETE FROM improvement_judgment WHERE pass_id = :pass AND agent = :agent")
                        .param("pass", passId)
                        .param("agent", judgment.agent())
                        .update();
                this.jdbc.sql("""
                        INSERT INTO improvement_judgment
                        (pass_id, agent, verdict, change_kind, suggestion, edits, pull_request, publish_note,
                        branch, diff)
                        VALUES (:pass, :agent, :verdict, :kind, :suggestion, :edits, :pull, :note, :branch, :diff)
                        """)
                        .param("pass", passId)
                        .param("agent", judgment.agent())
                        .param("verdict", judgment.verdict().name())
                        .param("kind", judgment.changeKind().name())
                        .param("suggestion", judgment.suggestion())
                        .param("edits", encode(judgment.edits()))
                        .param("pull", judgment.pullRequest())
                        .param("note", judgment.publishNote())
                        .param("branch", judgment.branch())
                        .param("diff", judgment.diff())
                        .update();
                insertTurn(passId, judgment.agent(), null, null, null, TurnKind.JUDGMENT, judgment.suggestion());
            });
        }
        catch (IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw failed("Improvement pass %s could not store a judgment", passId, ex);
        }
    }

    @Override
    public void replaceJudgment(UUID passId, Judgment judgment) {
        Objects.requireNonNull(judgment, "judgment");
        try {
            this.jdbc.sql("""
                    UPDATE improvement_judgment
                    SET publish_note = :note, branch = :branch, diff = :diff
                    WHERE pass_id = :pass AND agent = :agent
                    """)
                    .param("pass", passId)
                    .param("agent", judgment.agent())
                    .param("note", judgment.publishNote())
                    .param("branch", judgment.branch())
                    .param("diff", judgment.diff())
                    .update();
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not update a judgment", passId, ex);
        }
    }

    @Override
    public List<Judgment> judgments(UUID passId) {
        try {
            return this.jdbc.sql("""
                    SELECT agent, verdict, change_kind, suggestion, edits, pull_request, publish_note, branch, diff
                    FROM improvement_judgment WHERE pass_id = :pass ORDER BY agent
                    """)
                    .param("pass", passId)
                    .query((rs, row) -> judgment(rs))
                    .list();
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not list judgments", passId, ex);
        }
    }

    @Override
    public boolean deleteSuggestion(UUID passId, String agent) {
        if (agent == null || agent.isBlank()) {
            throw new IllegalArgumentException("A suggestion needs the agent it judges");
        }
        try {
            Boolean removed = this.transactions.execute(status -> {
                String state = this.jdbc.sql("SELECT state FROM improvement_pass WHERE id = :id")
                        .param("id", passId)
                        .query((rs, row) -> rs.getString("state"))
                        .optional()
                        .orElse(null);
                if (state == null || "OPEN".equals(state)) {
                    return false;
                }
                int deleted = this.jdbc.sql("""
                        DELETE FROM improvement_judgment WHERE pass_id = :pass AND agent = :agent
                        """)
                        .param("pass", passId)
                        .param("agent", agent)
                        .update();
                if (deleted == 0) {
                    return false;
                }
                this.jdbc.sql("""
                        DELETE FROM improvement_turn
                        WHERE pass_id = :pass AND kind = 'JUDGMENT' AND agent = :agent
                        """)
                        .param("pass", passId)
                        .param("agent", agent)
                        .update();
                long left = this.jdbc.sql("SELECT COUNT(*) FROM improvement_judgment WHERE pass_id = :pass")
                        .param("pass", passId)
                        .query((rs, row) -> rs.getLong(1))
                        .single();
                if (left == 0) {
                    this.jdbc.sql("DELETE FROM improvement_turn WHERE pass_id = :pass")
                            .param("pass", passId)
                            .update();
                }
                return true;
            });
            return Boolean.TRUE.equals(removed);
        }
        catch (RuntimeException ex) {
            throw failed("Improvement pass %s could not drop a suggestion", passId, ex);
        }
    }

    @Override
    public List<Judgment> recent(AgentId agent, int limit) {
        Objects.requireNonNull(agent, "agent");
        if (limit < 1) {
            throw new IllegalArgumentException("A recent-judgment limit starts at 1, not " + limit);
        }
        try {
            return this.jdbc.sql("""
                    SELECT agent, verdict, change_kind, suggestion, edits, pull_request, publish_note, branch, diff
                    FROM improvement_judgment WHERE agent = :agent
                    ORDER BY (SELECT opened_at FROM improvement_pass WHERE id = improvement_judgment.pass_id) DESC
                    LIMIT :limit
                    """)
                    .param("agent", agent.value())
                    .param("limit", limit)
                    .query((rs, row) -> judgment(rs))
                    .list();
        }
        catch (DataAccessException ex) {
            throw failed("Judgments for agent '%s' could not be read", agent.value(), ex);
        }
    }

    @Override
    public void markJudged(UUID passId) {
        try {
            int updated = this.jdbc.sql("""
                    UPDATE improvement_pass SET state = 'JUDGED', leased_until = NULL WHERE id = :id
                    """)
                    .param("id", passId)
                    .update();
            if (updated == 0) {
                throw new IllegalArgumentException("No improvement pass " + passId);
            }
        }
        catch (IllegalArgumentException ex) {
            throw ex;
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not be marked judged", passId, ex);
        }
    }

    @Override
    public List<PassView> list() {
        try {
            return this.jdbc.sql("""
                    SELECT id, work_id, status, state, opened_at, metrics
                    FROM improvement_pass ORDER BY opened_at, id
                    """)
                    .query((rs, row) -> view(rs.getObject("id", UUID.class), rs.getString("work_id"), rs.getString("status"),
                            rs.getString("state"), rs.getTimestamp("opened_at").toInstant(), rs.getString("metrics")))
                    .list();
        }
        catch (DataAccessException ex) {
            throw failed("Improvement passes could not be listed", "", ex);
        }
    }

    @Override
    public Optional<PassView> get(UUID passId) {
        try {
            return this.jdbc.sql("""
                    SELECT id, work_id, status, state, opened_at, metrics
                    FROM improvement_pass WHERE id = :id
                    """)
                    .param("id", passId)
                    .query((rs, row) -> view(rs.getObject("id", UUID.class), rs.getString("work_id"), rs.getString("status"),
                            rs.getString("state"), rs.getTimestamp("opened_at").toInstant(), rs.getString("metrics")))
                    .optional();
        }
        catch (DataAccessException ex) {
            throw failed("Improvement pass %s could not be read", passId, ex);
        }
    }

    @Override
    public int sweep(Instant olderThan) {
        Objects.requireNonNull(olderThan, "olderThan");
        try {
            return this.jdbc.sql("DELETE FROM improvement_pass WHERE opened_at < :older")
                    .param("older", Timestamp.from(olderThan))
                    .update();
        }
        catch (DataAccessException ex) {
            throw failed("Old improvement passes could not be removed", "", ex);
        }
    }

    private void insertTurn(UUID passId, String agent, Integer attempt, String parent, String model, TurnKind kind,
            String payload) {
        requirePass(passId);
        this.jdbc.sql("""
                INSERT INTO improvement_turn
                (pass_id, sequence, agent, attempt, parent_agent, model, kind, payload)
                SELECT :pass, COALESCE(MAX(sequence), 0) + 1, :agent, :attempt, :parent, :model, :kind, :payload
                FROM improvement_turn WHERE pass_id = :pass
                """)
                .param("pass", passId)
                .param("agent", agent)
                .param("attempt", attempt)
                .param("parent", parent)
                .param("model", model)
                .param("kind", kind.name())
                .param("payload", payload)
                .update();
    }

    private void requirePass(UUID passId) {
        UUID found = this.jdbc.sql("SELECT id FROM improvement_pass WHERE id = :id")
                .param("id", passId)
                .query(UUID.class)
                .optional()
                .orElse(null);
        if (found == null) {
            throw new IllegalArgumentException("No improvement pass " + passId);
        }
    }

    private static PassView view(UUID id, String work, String status, String state, Instant opened, String metrics) {
        return new PassView(id, new WorkId(work), status(status), state, opened, metrics);
    }

    private static RunStatus status(String status) {
        return status == null ? null : RunStatus.valueOf(status);
    }

    private static Judgment judgment(ResultSet rs) throws SQLException {
        return new Judgment(rs.getString("agent"), Verdict.valueOf(rs.getString("verdict")),
                ChangeKind.valueOf(rs.getString("change_kind")), rs.getString("suggestion"),
                decode(rs.getString("edits")), rs.getString("pull_request"), rs.getString("publish_note"),
                rs.getString("branch"), rs.getString("diff"));
    }

    /** One line per edit, its path and its content apart by a tab, so a path holding either cannot be kept. */
    private static String encode(List<FileEdit> edits) {
        StringBuilder out = new StringBuilder();
        for (FileEdit edit : edits) {
            if (edit.path().indexOf('\t') >= 0 || edit.path().indexOf('\n') >= 0) {
                throw new IllegalArgumentException("A file edit's path cannot hold a tab or a line break");
            }
            out.append(edit.path()).append('\t')
                    .append(Base64.getEncoder().encodeToString(edit.content().getBytes(StandardCharsets.UTF_8)))
                    .append('\n');
        }
        return out.toString();
    }

    private static List<FileEdit> decode(String stored) {
        if (stored.isEmpty()) {
            return List.of();
        }
        List<FileEdit> edits = new ArrayList<>();
        for (String line : stored.split("\n")) {
            int tab = line.indexOf('\t');
            String path = line.substring(0, tab);
            String content = new String(Base64.getDecoder().decode(line.substring(tab + 1)), StandardCharsets.UTF_8);
            edits.add(new FileEdit(path, content));
        }
        return edits;
    }

    private static IllegalStateException failed(String message, Object detail, RuntimeException ex) {
        return new IllegalStateException(message.formatted(detail), ex);
    }
}
