package com.davidparry.factory.adapter.jdbc;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.jdbc.JdbcAgentProcessSnapshotStore;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.UnreachableBackendContract;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JdbcUnreachableIT extends UnreachableBackendContract {

    private static final DataSource NOWHERE = new DriverManagerDataSource(
            "jdbc:postgresql://localhost:1/factory?connectTimeout=1", "factory", "factory");

    private static final JdbcClient JDBC = JdbcClient.create(NOWHERE);

    private static final TransactionTemplate TRANSACTIONS = new TransactionTemplate(
            new DataSourceTransactionManager(NOWHERE));

    @Override
    protected CheckedSnapshots unreachableSnapshots() {
        return new CheckedSnapshots(new JdbcAgentProcessSnapshotStore(new JdbcTemplate(NOWHERE)),
                new JdbcSnapshotIndex(JDBC));
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new CheckedContexts(new JdbcContexts(JDBC, new ContextCodec(JsonMapper.builder().build())));
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new JdbcPropositions(JDBC, null);
    }

    @Test
    void anUnreachableImprovementStoreNamesThePassButNotTheSuggestion() {
        ImprovementStore store = new JdbcImprovementStore(JDBC, TRANSACTIONS);
        UUID pass = UUID.randomUUID();
        String secret = "SECRET_SUGGESTION";
        Judgment judgment = Judgment.instruction("readiness", Verdict.MISSED, secret);
        TurnDraft turn = new TurnDraft("readiness", 1, null, "model", TurnKind.MODEL, secret);

        for (Runnable call : new Runnable[] {
                () -> store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z")),
                () -> store.append(pass, turn),
                () -> store.turns(pass),
                () -> store.finish(pass, RunStatus.FAILED, "metrics"),
                () -> store.discard(pass),
                () -> store.lease(Instant.parse("2026-11-23T12:00:00Z"), Duration.ofMinutes(1)),
                () -> store.release(pass),
                () -> store.saveJudgment(pass, judgment),
                () -> store.replaceJudgment(pass, judgment),
                () -> store.judgments(pass),
                () -> store.deleteSuggestion(pass, "readiness"),
                () -> store.recent(AgentId.READINESS, 1),
                () -> store.markJudged(pass),
                store::list,
                () -> store.get(pass),
                () -> store.sweep(Instant.parse("2026-11-23T12:00:00Z")) }) {
            assertThatThrownBy(call::run).isInstanceOf(IllegalStateException.class)
                    .hasMessageNotContaining(secret);
        }
    }
}
