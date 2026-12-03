package com.davidparry.factory.adapter.longterm;

import java.util.Objects;
import java.util.Optional;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.dice.agent.Memory;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.LongTermReference;
import com.davidparry.factory.adapter.pass.RunStart;
import com.davidparry.factory.adapter.pass.StepMemory;

/**
 * Gives a step's prompt what its pack's {@code long-term} block reads, as a DICE {@link Memory} over
 * the first context the run draws on: the most important propositions listed up front and, when the
 * block asks for it, DICE's memory tool, which searches the rest by meaning and by words. A pack
 * without the block, or a run on no context, reads nothing.
 */
public final class LongTermStepMemory implements StepMemory {

    private final PropositionRepository repository;

    private final int searchLimit;

    /** @param searchLimit the most propositions one search with the memory tool returns */
    public LongTermStepMemory(PropositionRepository repository, int searchLimit) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.searchLimit = searchLimit;
    }

    @Override
    public PromptRunner remember(PromptRunner runner, AgentPack pack, OperationContext context) {
        Optional<LongTermReference> reads = pack.memory();
        RunStart start = context.last(RunStart.class);
        if (reads.isEmpty() || start == null || start.contexts().isEmpty()) {
            return runner;
        }
        Memory memory = memory(reads.get(), start.contexts().getFirst());
        return reads.get().searchTool() ? runner.withReference(memory) : runner.withPromptContributor(memory);
    }

    Memory memory(LongTermReference reads, String context) {
        Memory memory = Memory.forContext(context)
                .withRepository(this.repository)
                .withTopic(reads.topic())
                .withMinConfidence(reads.minConfidence())
                .withDefaultLimit(this.searchLimit);
        if (reads.minImportance() != null) {
            double least = reads.minImportance();
            memory = memory.narrowedBy(query -> query.withMinImportance(least));
        }
        if (reads.eager() > 0) {
            int eager = reads.eager();
            memory = memory.withEagerQuery(
                    query -> query.withOrderBy(PropositionQuery.OrderBy.IMPORTANCE_DESC).withLimit(eager));
        }
        return memory;
    }
}
