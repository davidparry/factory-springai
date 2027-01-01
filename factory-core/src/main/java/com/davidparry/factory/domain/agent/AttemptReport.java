package com.davidparry.factory.domain.agent;

import java.util.List;

/**
 * What one attempt cost and chose, filled in by the agent while it runs so the attempt record can
 * keep it whether the attempt succeeds or fails. Confined to the thread running the attempt.
 */
public final class AttemptReport {

    /** The most tool calls kept for a judge, and the most characters of each. */
    public static final int TOOL_CALLS = 12;

    public static final int TOOL_CALL_CHARS = 800;

    private final List<String> toolCalls = new java.util.ArrayList<>();

    private long promptTokens;

    private long completionTokens;

    private int modelCalls;

    private int repairs;

    private long costMicros;

    private ContextSelection selection;

    private String fingerprint;

    private MemoryPackManifest pack;

    private String model;

    private List<String> routing = List.of();

    private int mcpCalls;

    private int mcpMatched;

    /**
     * Sets the attempt's totals so far: tokens, model calls and schema repairs, and
     * {@code costMicros}, what the calls cost in micro-dollars at the models' prices, 0 for unpriced
     * ones.
     */
    public void usage(long promptTokens, long completionTokens, int modelCalls, int repairs, long costMicros) {
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
        this.modelCalls = modelCalls;
        this.repairs = repairs;
        this.costMicros = costMicros;
    }

    /**
     * Records the memory selection the attempt used, or {@code null}, and the fingerprint of the
     * candidates it competed for.
     */
    public void context(ContextSelection selection, String fingerprint) {
        this.selection = selection;
        this.fingerprint = fingerprint;
    }

    /** Records the manifest of the memory pack the attempt's latest call was given. */
    public void pack(MemoryPackManifest pack) {
        this.pack = pack;
    }

    /**
     * {@code model} ended the attempt, by answering or by a failure that does not move the call to
     * another model, or is {@code null} when none did; {@code routing} says what happened to each
     * model tried or passed over, in the agent's order, such as
     * {@code claude-sonnet-5-5:rate-limited}.
     */
    public void routing(String model, List<String> routing) {
        this.model = model;
        this.routing = routing == null ? List.of() : List.copyOf(routing);
    }

    public long promptTokens() {
        return this.promptTokens;
    }

    public long completionTokens() {
        return this.completionTokens;
    }

    public long tokens() {
        return this.promptTokens + this.completionTokens;
    }

    public int modelCalls() {
        return this.modelCalls;
    }

    public int repairs() {
        return this.repairs;
    }

    public long costMicros() {
        return this.costMicros;
    }

    /** What the attempt's calls cost in US dollars at the models' prices. */
    public double costUsd() {
        return this.costMicros / 1_000_000.0;
    }

    /** The selector's choice this attempt used, or {@code null}. */
    public ContextSelection selection() {
        return this.selection;
    }

    /** The fingerprint of the memory this attempt competed for, or {@code null} before planning. */
    public String fingerprint() {
        return this.fingerprint;
    }

    /** The manifest of the memory pack the latest call was given, or {@code null} before one was. */
    public MemoryPackManifest pack() {
        return this.pack;
    }

    /** The model whose call ended the attempt, or {@code null} when none did. */
    public String model() {
        return this.model;
    }

    public List<String> routing() {
        return this.routing;
    }

    /**
     * Counts one MCP tool call this attempt made. {@code matched} is true when {@code params._meta}
     * carried this attempt's agent. A failed server call still matched; a missing or different
     * agent did not.
     */
    public void mcpCall(boolean matched) {
        this.mcpCalls++;
        if (matched) {
            this.mcpMatched++;
        }
    }

    /** Keeps one tool call and what it returned, cut short, for the judge of this attempt. */
    public synchronized void toolCall(String tool, String input, String result) {
        String call = tool + " " + input + " -> " + result;
        if (this.toolCalls.size() < TOOL_CALLS) {
            this.toolCalls.add(call.substring(0, Math.min(call.length(), TOOL_CALL_CHARS)));
        }
    }

    public synchronized List<String> toolCalls() {
        return List.copyOf(this.toolCalls);
    }

    /** Adds what {@code other} cost to this attempt. */
    public void add(AttemptReport other) {
        usage(this.promptTokens + other.promptTokens, this.completionTokens + other.completionTokens,
                this.modelCalls + other.modelCalls, this.repairs + other.repairs, this.costMicros + other.costMicros);
    }

    public int mcpCalls() {
        return this.mcpCalls;
    }

    public int mcpMatched() {
        return this.mcpMatched;
    }

    /** True when every MCP call carried this agent, including an attempt that made none. */
    public boolean mcpVerified() {
        return this.mcpCalls == this.mcpMatched;
    }
}
