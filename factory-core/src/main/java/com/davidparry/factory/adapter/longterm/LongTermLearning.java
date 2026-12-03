package com.davidparry.factory.adapter.longterm;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.embabel.agent.core.AgentProcess;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.revision.PropositionReviser;
import com.embabel.dice.proposition.revision.RevisionResult;

import com.davidparry.factory.adapter.pass.RunLearning;
import com.davidparry.factory.adapter.pass.RunStart;

/**
 * Leaves what a completed run learned in each context it ran on. What the proposers offer is revised
 * by DICE against what the context already holds, so a proposition that repeats an earlier one
 * reinforces it, one that refines it is merged with it, and one that contradicts it lowers its
 * confidence; what revision returns is saved. DICE's dream loop then consolidates the context once
 * enough has changed in it. When revision fails, the propositions are saved as they were offered.
 */
public final class LongTermLearning implements RunLearning {

    /** The model role DICE revises and abstracts propositions on. */
    public static final String ROLE = "dice-revision";

    private static final Logger log = LoggerFactory.getLogger(LongTermLearning.class);

    private final PropositionRepository repository;

    private final List<Proposer> proposers;

    private final PropositionReviser reviser;

    private final DreamLoop dreamLoop;

    private final Clock clock;

    public LongTermLearning(PropositionRepository repository, List<Proposer> proposers, PropositionReviser reviser,
            DreamLoop dreamLoop, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.proposers = List.copyOf(proposers);
        this.reviser = Objects.requireNonNull(reviser, "reviser");
        this.dreamLoop = Objects.requireNonNull(dreamLoop, "dreamLoop");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void learned(AgentProcess process) {
        RunStart start = process.last(RunStart.class);
        if (start == null) {
            return;
        }
        Instant now = this.clock.instant();
        for (String context : start.contexts()) {
            List<Proposition> offered = new ArrayList<>();
            this.proposers.forEach(proposer -> offered.addAll(proposer.propose(process, context, now)));
            if (!offered.isEmpty()) {
                this.repository.saveAll(revised(process.getId(), context, offered));
                this.dreamLoop.consolidate(context);
            }
        }
    }

    private List<Proposition> revised(String run, String context, List<Proposition> offered) {
        try {
            return this.reviser.reviseAll(offered, this.repository).stream()
                    .flatMap(LongTermLearning::saved)
                    .toList();
        }
        catch (RuntimeException ex) {
            log.warn("Could not revise run {}'s {} propositions against context '{}'; saving them as offered: {}", run,
                    offered.size(), context, ex.toString());
            return offered;
        }
    }

    /** What one revision leaves to save: the contradicted proposition goes back with less confidence. */
    private static Stream<Proposition> saved(RevisionResult result) {
        return switch (result) {
            case RevisionResult.New created -> Stream.of(created.getProposition());
            case RevisionResult.Merged merged -> Stream.of(merged.getRevised());
            case RevisionResult.Reinforced reinforced -> Stream.of(reinforced.getRevised());
            case RevisionResult.Contradicted contradicted -> Stream.of(contradicted.getOriginal(), contradicted.getNew());
            case RevisionResult.Generalized generalized -> Stream.of(generalized.getProposition());
        };
    }
}
