/**
 * Long-term memory: propositions that outlive a run, each scoped to a memory context, after DICE's
 * propose, gate and persist pipeline. A {@link Proposer} reads a completed run's board,
 * {@link AdmissionGates} decide whether a proposal is dropped, reinforces an active proposition or is
 * stored, and {@link ConsolidationPass} folds a type's active propositions into one summary. Agents
 * read it through {@link LongTermMemory}; adapters implement {@link PropositionRepository}, which
 * deletes nothing.
 */
@ApplicationModule(id = "longterm", displayName = "Long-term memory", allowedDependencies = "memory")
package com.davidparry.factory.domain.longterm;

import org.springframework.modulith.ApplicationModule;
