package com.davidparry.factory.contract;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.SnapshotIndex;

/** The unreachable-backend contract against stores that fail every call as a client on a down backend does. */
class UnreachableStoresTest extends UnreachableBackendContract {

    @Override
    protected CheckedSnapshots unreachableSnapshots() {
        return new CheckedSnapshots(unreachable(AgentProcessSnapshotStore.class), unreachable(SnapshotIndex.class));
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new CheckedContexts(unreachable(ContextRepository.class));
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new StoredPropositionRepository(null) {

            @Override
            protected void put(Proposition proposition, float[] embedding) {
                throw refused();
            }

            @Override
            protected Optional<Stored> get(String id) {
                throw refused();
            }

            @Override
            protected List<Stored> all() {
                throw refused();
            }

            @Override
            protected List<Stored> inContext(String context) {
                throw refused();
            }

            @Override
            protected boolean remove(String id) {
                throw refused();
            }

            @Override
            protected int size() {
                throw refused();
            }
        };
    }

    private static <T> T unreachable(Class<T> port) {
        return port.cast(Proxy.newProxyInstance(port.getClassLoader(), new Class<?>[] { port },
                (proxy, method, args) -> {
                    throw refused();
                }));
    }

    private static IllegalStateException refused() {
        return new IllegalStateException("Connection refused");
    }
}
