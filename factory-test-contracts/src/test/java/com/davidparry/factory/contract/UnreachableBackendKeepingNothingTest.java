package com.davidparry.factory.contract;

import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

/** The unreachable-backend contract for a backend that keeps none of the three parts, so each check is skipped. */
class UnreachableBackendKeepingNothingTest extends UnreachableBackendContract {

    @Override
    protected MemoryStore unreachableMemoryStore() {
        return null;
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return null;
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return null;
    }
}
