package com.davidparry.factory.contract;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.support.InMemoryContext;

import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.ContextUpdates;
import com.davidparry.factory.adapter.memory.FactoryContext;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What every store of Embabel contexts must do: keep a context's objects in order with their types,
 * save a factory context only at the version it was read at, so a writer that lost a race is
 * refused and reads again, and save any other context over whatever is stored. Each backend's test
 * extends this class and supplies a repository on a reachable backend through {@link #newContexts()}.
 */
public abstract class ContextRepositoryContract {

    /** A repository on a reachable backend. */
    protected abstract ContextRepository newContexts();

    @Test
    void createsAnEmptyContextOnce() {
        ContextRepository contexts = newContexts();
        String id = unique("context");

        Context created = contexts.createWithId(id);

        assertThat(created.getId()).isEqualTo(id);
        assertThat(created.getObjects()).isEmpty();
        assertThat(((FactoryContext) contexts.findById(id)).version()).isEqualTo(1);
        assertThatThrownBy(() -> contexts.createWithId(id)).isInstanceOf(ContextConflictException.class);
        assertThat(contexts.create().getId()).isNotBlank().isNotEqualTo(id);
    }

    @Test
    void keepsObjectsInOrderWithTheirTypes() {
        ContextRepository contexts = newContexts();
        String id = unique("context");
        FactoryContext context = FactoryContext.empty(id);
        context.addObject(new WorkId("work-1"));
        context.addObject(new ContextId("product:billing"));
        context.bind("work", new WorkId("work-2"));

        contexts.save(context);

        assertThat(contexts.findById(id).getObjects()).containsExactly(new WorkId("work-1"),
                new ContextId("product:billing"), new WorkId("work-2"));
    }

    @Test
    void savesAFactoryContextOnlyAtTheVersionItWasReadAt() {
        ContextRepository contexts = newContexts();
        String id = unique("context");
        contexts.createWithId(id);
        Context first = contexts.findById(id);
        Context second = contexts.findById(id);
        first.addObject(new WorkId("first"));
        second.addObject(new WorkId("second"));

        Context saved = contexts.save(first);

        assertThat(((FactoryContext) saved).version()).isEqualTo(2);
        assertThatThrownBy(() -> contexts.save(second)).isInstanceOf(ContextConflictException.class);
        assertThat(contexts.findById(id).getObjects()).containsExactly(new WorkId("first"));
        Context reread = contexts.findById(id);
        reread.addObject(new WorkId("second"));
        contexts.save(reread);
        assertThat(contexts.findById(id).getObjects()).containsExactly(new WorkId("first"), new WorkId("second"));
    }

    @Test
    void refusesANewContextWhoseIdIsTaken() {
        ContextRepository contexts = newContexts();
        String id = unique("context");
        contexts.save(FactoryContext.empty(id));

        assertThatThrownBy(() -> contexts.save(FactoryContext.empty(id))).isInstanceOf(ContextConflictException.class);
    }

    @Test
    void savesAnyOtherContextOverWhatIsStored() {
        ContextRepository contexts = newContexts();
        String id = unique("context");
        contexts.createWithId(id);
        InMemoryContext embabel = new InMemoryContext(id);
        embabel.addObject(new WorkId("over"));

        contexts.save(embabel);
        contexts.save(embabel);

        FactoryContext found = (FactoryContext) contexts.findById(id);
        assertThat(found.getObjects()).containsExactly(new WorkId("over"));
        assertThat(found.version()).isEqualTo(3);
    }

    @Test
    void keepsEveryWriterOfAContextThatUpdatesIt() throws Exception {
        ContextRepository contexts = newContexts();
        String id = unique("context");
        int writers = 6;
        ExecutorService pool = Executors.newFixedThreadPool(writers);
        try {
            List<Future<?>> done = IntStream.range(0, writers)
                .mapToObj(writer -> pool.submit(() -> ContextUpdates.update(contexts, id, context -> {
                    context.addObject(new WorkId("writer-" + writer));
                    return true;
                })))
                .<Future<?>>map(future -> future)
                .toList();
            for (Future<?> each : done) {
                each.get();
            }
        }
        finally {
            pool.shutdownNow();
        }

        assertThat(contexts.findById(id).getObjects()).hasSize(writers);
    }

    @Test
    void forgetsADeletedContext() {
        ContextRepository contexts = newContexts();
        String id = unique("context");
        Context created = contexts.createWithId(id);

        contexts.delete(created);
        contexts.delete(created);

        assertThat((Object) contexts.findById(id)).isNull();
        assertThat((Object) contexts.findById(unique("context"))).isNull();
    }
}
