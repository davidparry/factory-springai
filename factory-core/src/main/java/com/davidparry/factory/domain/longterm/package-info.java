/**
 * Long-term memory: propositions that outlive a run, each scoped to a memory context, after DICE's
 * propose, gate and persist pipeline. A {@link Proposer} reads a completed run's board, and
 * {@link MemoryAdmissionService} is the one way a proposal is written: under the context's lock, an
 * {@link AdmissionPolicy} decides whether it is dropped, reinforces what is held, or is stored. A
 * {@link Consolidator} then builds the level-1 propositions. Off by default,
 * {@code factory.memory.v2.knowledge.enabled} swaps {@link GateAdmissionPolicy} and
 * {@link ConsolidationPass} for {@link FactAdmissionPolicy}, which judges by {@link FactKey} and
 * {@link Authority}, and {@link TopicViewBuilder}. Agents read it through {@link LongTermMemory};
 * adapters implement {@link PropositionRepository}, which deletes nothing.
 */
@ApplicationModule(id = "longterm", displayName = "Long-term memory", allowedDependencies = "memory")
package com.davidparry.factory.domain.longterm;

import org.springframework.modulith.ApplicationModule;
