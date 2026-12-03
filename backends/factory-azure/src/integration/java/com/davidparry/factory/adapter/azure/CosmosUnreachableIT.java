package com.davidparry.factory.adapter.azure;

import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.UnreachableBackendContract;

/** Containers in a database that was never created stand in for an account that is gone. */
class CosmosUnreachableIT extends UnreachableBackendContract {

    @Override
    protected CheckedSnapshots unreachableSnapshots() {
        return CheckedSnapshots.of(new CosmosSnapshots(FlociAzure.missingContainers()));
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new CheckedContexts(
                new CosmosContexts(FlociAzure.missingContainers(), new ContextCodec(JsonMapper.builder().build())));
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new CosmosPropositions(FlociAzure.missingContainers(), null);
    }
}
