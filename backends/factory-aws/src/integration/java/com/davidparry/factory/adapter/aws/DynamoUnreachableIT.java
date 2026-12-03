package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterAll;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.UnreachableBackendContract;

class DynamoUnreachableIT extends UnreachableBackendContract {

    private static final DynamoMemoryTables NOWHERE = FlociAws.unreachableTables();

    @AfterAll
    static void close() {
        NOWHERE.close();
    }

    @Override
    protected CheckedSnapshots unreachableSnapshots() {
        return CheckedSnapshots.of(new DynamoSnapshots(NOWHERE));
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new CheckedContexts(new DynamoContexts(NOWHERE, new ContextCodec(JsonMapper.builder().build())));
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new DynamoPropositions(NOWHERE, null);
    }
}
