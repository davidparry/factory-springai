package com.davidparry.factory.contract;

import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;

class InMemoryPropositionRepositoryTest extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newRepository() {
        return new InMemoryPropositionRepository();
    }
}
