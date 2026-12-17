package com.davidparry.factory.domain.agent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.davidparry.factory.domain.longterm.LongTermMemory;

/**
 * Builds one call's memory pack. Each source offers its candidates in turn: the board, then
 * long-term facts, then any source a module adds. A candidate the {@link EligibilityPolicy} refuses
 * is left out whatever its rank, and so is one that only repeats the task or what an earlier
 * candidate says, and one from a staged pack block while the {@link MemoryRollout} does not name
 * the agent. The {@link ContextPlanner} fits the rest to the model's budget, required memory first,
 * and the manifest names every candidate left out and why. A pack is built before each model's
 * call, so a call that moves to another model gets a pack planned for that model's window. The
 * {@link ManifestPolicy} decides what the call's attempt keeps of it.
 */
public final class MemoryComposer {

    private final List<CandidateSource> sources;

    private final EligibilityPolicy eligibility;

    private final ManifestPolicy manifests;

    private final MemoryRollout rollout;

    /**
     * {@code sources} are asked in this order, and an earlier source's candidate wins a repeat. Only
     * the agents {@code rollout} names see what a staged block offers.
     */
    public MemoryComposer(List<CandidateSource> sources, EligibilityPolicy eligibility, ManifestPolicy manifests,
            MemoryRollout rollout) {
        this.sources = List.copyOf(sources);
        this.eligibility = Objects.requireNonNull(eligibility, "eligibility");
        this.manifests = Objects.requireNonNull(manifests, "manifests");
        this.rollout = Objects.requireNonNull(rollout, "rollout");
    }

    /** A composer whose staged blocks reach no agent's prompt. */
    public MemoryComposer(List<CandidateSource> sources, EligibilityPolicy eligibility, ManifestPolicy manifests) {
        this(sources, eligibility, manifests, MemoryRollout.none());
    }

    /**
     * The board, then {@code longTerm}'s eager facts, then {@code more}, under the standard eligibility
     * rules, with each attempt keeping what {@code manifests} keeps of its pack and the agents
     * {@code rollout} names seeing what their staged blocks offer.
     */
    public static MemoryComposer standard(LongTermMemory longTerm, List<CandidateSource> more,
            ManifestPolicy manifests, MemoryRollout rollout) {
        List<CandidateSource> sources = new ArrayList<>(List.of(new BoardCandidates(), new FactCandidates(longTerm)));
        sources.addAll(more);
        return new MemoryComposer(sources, new EligibilityPolicy(), manifests, rollout);
    }

    /**
     * The pack for {@code query}'s call, planned by {@code planner}, or a {@code context-budget}
     * {@link StepFailureException} when the task or the required memory cannot fit. {@code frame} is
     * the call's request without its memory: the budget, whether the agent has the board tools, the
     * earlier attempt's selection and the retry note.
     */
    public MemoryPack compose(MemoryQuery query, ContextRequest frame, ContextPlanner planner) {
        Objects.requireNonNull(query, "query");
        Objects.requireNonNull(frame, "frame");
        Objects.requireNonNull(planner, "planner");
        String task = query.task().strip();
        List<ContextCandidate> candidates = new ArrayList<>();
        List<MemoryPackManifest.Omission> omitted = new ArrayList<>();
        Set<String> said = new HashSet<>();
        long generation = 0;
        boolean live = this.rollout.live(query.spec().id());
        for (CandidateSource source : this.sources) {
            CandidateOffer offer = source.offer(query);
            generation = Math.max(generation, offer.generation());
            Optional<OmissionReason> shadow = offer.staged() && !live ? Optional.of(OmissionReason.SHADOW)
                    : Optional.empty();
            Set<String> saidHere = new HashSet<>();
            for (OfferedCandidate offered : offer.candidates()) {
                String text = offered.candidate().text().strip();
                Optional<OmissionReason> refused = this.eligibility.refusal(query, offered.traits())
                        .or(() -> repeated(text, task, said, source.keepsRepeats() ? Set.of() : saidHere))
                        .or(() -> shadow);
                if (refused.isPresent()) {
                    omitted.add(new MemoryPackManifest.Omission(offered.candidate().id(), refused.get()));
                }
                else {
                    saidHere.add(text);
                    candidates.add(offered.candidate());
                }
            }
            said.addAll(saidHere);
        }
        String revision = query.profileRevision();
        ContextPlan plan = planner.plan(frame.withMemory(candidates, revision, generation));
        plan.omitted().forEach(id -> omitted.add(new MemoryPackManifest.Omission(id, OmissionReason.CONTEXT_BUDGET)));
        return new MemoryPack(plan, MemoryPackManifest.of(query.head(), generation, revision, plan.included(),
                omitted, plan.memoryBudget(), plan.memoryTokens()));
    }

    /** Puts on {@code report} what this composer's {@link ManifestPolicy} keeps of {@code pack}. */
    public void record(AttemptReport report, MemoryPack pack) {
        this.manifests.record(report, pack);
    }

    /** Tells every source which candidates, by id, an answered call was shown. */
    public void shown(Collection<String> ids) {
        List<String> shown = List.copyOf(ids);
        this.sources.forEach(source -> source.shown(shown));
    }

    private static Optional<OmissionReason> repeated(String text, String task, Set<String> said,
            Set<String> saidHere) {
        if (text.equals(task)) {
            return Optional.of(OmissionReason.REPEATS_TASK);
        }
        if (said.contains(text) || saidHere.contains(text)) {
            return Optional.of(OmissionReason.REPEATS_MEMORY);
        }
        return Optional.empty();
    }
}
