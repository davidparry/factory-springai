package com.davidparry.factory.adapter.llm;

import java.time.Instant;
import java.util.List;

/**
 * The spend rows a ledger shared across processes keeps: each holds the tokens and micro-dollars of
 * one spend under a key, and rows are read back by key from a moment on. {@link StoreTokenLedger}
 * writes them, and rows that two processes add at the same moment are both kept.
 */
public interface SpendStore {

    /**
     * Adds a row under {@code key}: {@code tokens} costing {@code costMicros}, spent at {@code at}.
     */
    void add(String key, Instant at, long tokens, long costMicros);

    /** The rows under {@code key} spent at or after {@code since}, in any order. */
    List<Entry> since(String key, Instant since);

    /** One spend: when it was made, its tokens, and its cost in micro-dollars. */
    record Entry(Instant at, long tokens, long costMicros) {
    }
}
