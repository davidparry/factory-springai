package com.davidparry.factory.domain.longterm;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * A pack's {@code long-term} block: which of its run's long-term memory an agent sees, how much of
 * it goes straight into the prompt, and whether the model may search for the rest.
 *
 * @param topic what the memory is for; it heads search results
 * @param eagerLimit propositions put in the prompt up front; 0 for none
 * @param searchTool whether the agent gets the {@code memorySearch} tool
 * @param staged whether only the prompts of agents named in {@code factory.memory.v2.compose.agents}
 *        hold its facts; every other agent's manifest names them as shadow. A staged block adds no
 *        search tool, which would reach the agent before its facts do.
 */
public record LongTermReference(String topic, Set<KnowledgeType> types, double minConfidence,
        PropositionQuery.Order eagerOrder, int eagerLimit, boolean searchTool, boolean staged) {

    public LongTermReference {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("A long-term reference needs a topic");
        }
        topic = topic.strip();
        types = types == null || types.isEmpty() ? EnumSet.allOf(KnowledgeType.class) : EnumSet.copyOf(types);
        types = Set.copyOf(types);
        if (!(minConfidence >= 0 && minConfidence <= 1)) {
            throw new IllegalArgumentException("min-confidence lies in [0, 1], not " + minConfidence);
        }
        Objects.requireNonNull(eagerOrder, "eagerOrder");
        if (eagerLimit < 0) {
            throw new IllegalArgumentException("An eager limit cannot be negative");
        }
        if (staged && searchTool) {
            throw new IllegalArgumentException("A staged long-term block cannot add the search tool");
        }
    }

    /** A block every agent's prompt reads as soon as its pack declares it. */
    public LongTermReference(String topic, Set<KnowledgeType> types, double minConfidence,
            PropositionQuery.Order eagerOrder, int eagerLimit, boolean searchTool) {
        this(topic, types, minConfidence, eagerOrder, eagerLimit, searchTool, false);
    }

    /** Everything this reference may ever see in the context; searches only narrow it. */
    public PropositionQuery scope(ContextId context) {
        return PropositionQuery.forContext(context).withTypes(this.types).withMinEffectiveConfidence(this.minConfidence);
    }

    public PropositionQuery eager(ContextId context) {
        return scope(context).orderedBy(this.eagerOrder).withLimit(Math.max(1, this.eagerLimit));
    }
}
