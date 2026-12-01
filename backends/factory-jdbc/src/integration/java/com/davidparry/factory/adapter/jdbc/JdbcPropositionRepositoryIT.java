package com.davidparry.factory.adapter.jdbc;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.PropositionRepository;

class JdbcPropositionRepositoryIT extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newRepository() {
        return JdbcMemoryDatabase.propositionRepository();
    }
}
