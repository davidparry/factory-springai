package com.davidparry.factory.domain.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;

/**
 * The durable record of one attempt at a step, kept in the {@code attempts} slice of the work's
 * board. A success is appended in the same write as the agent's output, so a step is either done and
 * recorded or not done at all; a failure is appended on its own.
 *
 * <p>{@code output} is the encoded result, so a resumed run can hand it to later steps without
 * running the step again. It and {@code selectionReason} are left out of {@link #toString()}.
 *
 * <p>{@code model} is the model whose call ended the attempt, so every verdict records which judge
 * produced it, and {@code routing} what happened to each model tried or passed over, in the agent's
 * order, such as {@code claude-sonnet-5-5:rate-limited}. Records written before routing existed
 * have neither.
 * {@code costUsd} is what its calls cost in US dollars at the models' prices, 0 in records written
 * before prices existed.
 *
 * <p>{@code packDigest}, {@code profileRevision} and {@code sessionGeneration} come from the
 * {@link MemoryPackManifest} of the latest call's memory, whose details land in the
 * {@code memory-packs} slice in the same write. An attempt that never planned a call, and a record
 * written before manifests existed, have none of them.
 */
public record StepAttempt(String step, String agent, int number, Result result, String failureKind, String reason,
        String detail, long promptTokens, long completionTokens, int modelCalls, int repairs, double costUsd,
        List<String> selectedIds, Double selectionConfidence, String selectionReason, String fingerprint,
        String outputType, String output, String model, List<String> routing, String packDigest,
        String profileRevision, Long sessionGeneration) {

    public enum Result {
        SUCCEEDED, FAILED
    }

    public StepAttempt {
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(result, "result");
        if (number < 1) {
            throw new IllegalArgumentException("Attempts are numbered from 1, not " + number);
        }
        if (result == Result.FAILED && (failureKind == null || reason == null)) {
            throw new IllegalArgumentException("A failed attempt needs its failure");
        }
        if (result == Result.SUCCEEDED && (outputType == null || output == null)) {
            throw new IllegalArgumentException("A successful attempt needs its output");
        }
        selectedIds = selectedIds == null ? List.of() : List.copyOf(selectedIds);
        routing = routing == null ? List.of() : List.copyOf(routing);
    }

    public static StepAttempt succeeded(AttemptContext attempt, AgentId agent, String outputType, String output) {
        AttemptReport report = attempt.report();
        ContextSelection selection = report.selection();
        MemoryPackManifest pack = report.pack();
        return new StepAttempt(attempt.step().value(), agent.value(), attempt.number(), Result.SUCCEEDED, null, null,
                null, report.promptTokens(), report.completionTokens(), report.modelCalls(), report.repairs(),
                report.costUsd(), selection == null ? List.of() : selection.ids(),
                selection == null ? null : selection.confidence(),
                selection == null ? null : selection.reason(), report.fingerprint(), outputType, output,
                report.model(), report.routing(), pack == null ? null : pack.digest(),
                pack == null ? null : pack.profileRevision(), pack == null ? null : pack.sessionGeneration());
    }

    public static StepAttempt failed(AttemptContext attempt, AgentId agent, StepFailure failure) {
        AttemptReport report = attempt.report();
        ContextSelection selection = report.selection();
        MemoryPackManifest pack = report.pack();
        return new StepAttempt(attempt.step().value(), agent.value(), attempt.number(), Result.FAILED, failure.kind(),
                failure.reason(), failure.detail(), report.promptTokens(), report.completionTokens(),
                report.modelCalls(), report.repairs(), report.costUsd(), selection == null ? List.of() : selection.ids(),
                selection == null ? null : selection.confidence(), selection == null ? null : selection.reason(),
                report.fingerprint(), null, null, report.model(), report.routing(), pack == null ? null : pack.digest(),
                pack == null ? null : pack.profileRevision(), pack == null ? null : pack.sessionGeneration());
    }

    /**
     * What records this attempt on the board: this record in the {@code attempts} slice, then
     * {@code pack}, the manifest it names, in the {@code memory-packs} slice when there is one.
     */
    public List<NewEntry> entries(MemoryCodec codec, MemoryPackManifest pack) {
        List<NewEntry> entries = new ArrayList<>(List.of(codec.entry(MemoryId.ATTEMPTS, this)));
        if (pack != null) {
            entries.add(codec.entry(MemoryId.MEMORY_PACKS, pack));
        }
        return entries;
    }

    public boolean succeeded() {
        return this.result == Result.SUCCEEDED;
    }

    /** The failure this attempt recorded, or {@code null} for a success. */
    public StepFailure failure() {
        return succeeded() ? null : StepFailure.of(this.failureKind, this.reason, this.detail);
    }

    public long tokens() {
        return this.promptTokens + this.completionTokens;
    }

    /** The attempt's report rebuilt from this record, so the next attempt can reuse what it chose. */
    public AttemptReport report() {
        AttemptReport report = new AttemptReport();
        report.usage(this.promptTokens, this.completionTokens, this.modelCalls, this.repairs,
                Math.round(this.costUsd * 1_000_000));
        ContextSelection selection = this.selectedIds.isEmpty() || this.selectionConfidence == null ? null
                : new ContextSelection(this.selectedIds, this.selectionConfidence, this.selectionReason);
        report.context(selection, this.fingerprint);
        report.routing(this.model, this.routing);
        return report;
    }

    @Override
    public String toString() {
        return "StepAttempt[step=%s, agent=%s, number=%d, result=%s, failure=%s, tokens=%d, costUsd=%s, modelCalls=%d, repairs=%d, selected=%s, model=%s, routing=%s]"
                .formatted(this.step, this.agent, this.number, this.result,
                        succeeded() ? "none" : this.failureKind + ":" + this.reason, tokens(), this.costUsd,
                        this.modelCalls, this.repairs, this.selectedIds, this.model, this.routing);
    }
}
