package com.davidparry.factory.backend;

import java.util.List;

/**
 * A part of the factory whose backend is chosen in configuration, such as the board, long-term
 * memory, run messages or the prompt screen. Each reads its settings in order and takes the first
 * one set: a memory part reads its own key, then {@code factory.memory.backend}; messages, archive
 * and secrets read their own key, then {@code factory.cloud}; spend, events, the screen, the
 * improvement replay and episodes read only their own. With nothing set, memory parts, spend, the
 * improvement replay and episodes stay in this process ({@code memory}), messages, archive and
 * secrets stay local ({@code local}) and the screen looks only for phrases ({@code phrases}). Events
 * are the one list: every backend in it publishes, and it is empty by default.
 */
public enum BackendComponent {

    /** The run board: {@code MemoryStore}. */
    BOARD("board", "memory", "factory.memory.board.backend", "factory.memory.backend"),

    /** Memory contexts: {@code ContextRepository}. */
    CONTEXT("context", "memory", "factory.memory.context.backend", "factory.memory.backend"),

    /** Long-term propositions: {@code PropositionRepository}. */
    LONG_TERM("long-term", "memory", "factory.memory.long-term.backend", "factory.memory.backend"),

    /** Per-context locks: {@code ContextLocks}. */
    LOCKS("locks", "memory", "factory.memory.locks.backend", "factory.memory.backend"),

    /** Publishers of board changes: {@code MemoryListener}. */
    EVENTS("events", null, "factory.memory.events.backends"),

    /** Model spend: {@code SpendStore}. */
    SPEND("spend", "memory", "factory.spend.backend"),

    /** The run intake queue and status topic: {@code MessageQueue} and {@code MessageTopic}. */
    MESSAGES("messages", "local", "factory.messages.backend", "factory.cloud"),

    /** Finished runs: {@code ObjectStore}. */
    ARCHIVE("archive", "local", "factory.archive.backend", "factory.cloud"),

    /** Secrets read by name: {@code SecretReader}. */
    SECRETS("secrets", "local", "factory.secrets.backend", "factory.cloud"),

    /** The model that judges text sent to the factory for the prompt screen: {@code ScreenModel}. */
    SCREEN("screen", "phrases", "factory.screen.backend"),

    /**
     * The replay of finished passes: {@code ImprovementStore}. {@code memory} keeps it in this
     * process; {@code jdbc} keeps it in Postgres.
     */
    IMPROVEMENT("improvement", "memory", "factory.improvement.backend"),

    /**
     * What each step of a finished run did and how it ended: {@code EpisodeRepository}. Every memory
     * backend keeps them, but this part reads only its own key, not {@code factory.memory.backend}, so
     * a stack that names no store for them keeps them in this process, and each profile that moves
     * memory sets this key beside it.
     */
    EPISODES("episodes", "memory", "factory.memory.episodes.backend");

    private final String id;

    private final String fallback;

    private final List<String> keys;

    BackendComponent(String id, String fallback, String... keys) {
        this.id = id;
        this.fallback = fallback;
        this.keys = List.of(keys);
    }

    /** The name configuration, messages and {@code /actuator/info} use, such as {@code long-term}. */
    public String id() {
        return this.id;
    }

    /** Whether several backends can serve it at once; only events can. */
    public boolean many() {
        return this.fallback == null;
    }

    /** The settings read, most specific first. */
    public List<String> keys() {
        return this.keys;
    }

    /** The backend used when no setting is present; events have none. */
    String fallback() {
        return this.fallback;
    }
}
