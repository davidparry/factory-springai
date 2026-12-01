package com.davidparry.factory.adapter.jdbc;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

/**
 * Postgres advisory locks, so every instance on the database takes its turn on a context. The work
 * runs in one transaction that takes the lock first: the lock is released when the transaction
 * ends, and the work's writes commit or roll back together.
 */
public final class JdbcContextLocks implements ContextLocks {

    /** Keeps these locks apart from other advisory locks taken in the same database. */
    static final int LOCK_SPACE = 0x4354_5854;

    private final JdbcClient jdbc;

    private final TransactionTemplate transactions;

    public JdbcContextLocks(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public void withLock(ContextId context, Runnable work) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(work, "work");
        this.transactions.executeWithoutResult(status -> {
            this.jdbc.sql("SELECT pg_advisory_xact_lock(:space, :key)")
                    .param("space", LOCK_SPACE)
                    .param("key", context.value().hashCode())
                    .query()
                    .singleRow();
            work.run();
        });
    }
}
