package com.davidparry.factory.contract;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;

import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;

/** The unreachable-backend contract against stores that fail every call as an adapter on a down backend does. */
class UnreachableStoresTest extends UnreachableBackendContract {

    @Override
    protected MemoryStore unreachableMemoryStore() {
        return unreachable(MemoryStore.class);
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return unreachable(ContextRepository.class);
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return unreachable(PropositionRepository.class);
    }

    @Override
    protected EpisodeRepository unreachableEpisodes() {
        return unreachable(EpisodeRepository.class);
    }

    private static <T> T unreachable(Class<T> port) {
        return port.cast(Proxy.newProxyInstance(port.getClassLoader(), new Class<?>[] { port },
                (proxy, method, args) -> {
                    throw new IllegalStateException(subject(args == null ? null : args[0]) + " could not be reached",
                            new IllegalStateException("Connection refused"));
                }));
    }

    private static String subject(Object first) {
        return switch (first) {
            case WorkId work -> "The board for work '" + work.value() + "'";
            case ContextId context -> "Memory context '" + context.value() + "'";
            case MemoryContext context -> "Memory context '" + context.id().value() + "'";
            case Proposition proposition -> "Long-term memory of context '" + proposition.context().value() + "'";
            case PropositionQuery query -> "Long-term memory of context '" + query.contextId().value() + "'";
            case UUID id -> "Proposition " + id;
            case Long id -> "Proposition " + id;
            case List<?> ids -> "The access times of " + ids.size() + " propositions";
            case Episode episode -> "The episode of step '" + episode.step().value() + "'";
            case EpisodeQuery query -> "The episodes of agent '" + query.agent().value() + "'";
            case null -> "Memory context '(new)'";
            default -> throw new IllegalArgumentException("No subject for " + first.getClass().getSimpleName());
        };
    }
}
