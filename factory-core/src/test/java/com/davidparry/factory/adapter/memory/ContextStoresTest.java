package com.davidparry.factory.adapter.memory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.Context;
import com.embabel.agent.core.support.InMemoryBlackboard;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ContextStoresTest {

    private final ContextCodec codec = new ContextCodec(JsonMapper.builder().build());

    @Test
    void aContextReadsBackFromItsDocumentAndFromItsObjects() {
        FactoryContext context = new FactoryContext("billing", 4,
                List.of(new RequirementsDocument("Charge the card."), PriorAnswer.person("Euros.")));

        FactoryContext document = this.codec.read(this.codec.write(context));
        FactoryContext objects = this.codec.readObjects("billing", 7, this.codec.writeObjects(context));

        assertThat(document.getId()).isEqualTo("billing");
        assertThat(document.version()).isEqualTo(4);
        assertThat(document.getObjects()).containsExactlyElementsOf(context.getObjects());
        assertThat(objects.version()).isEqualTo(7);
        assertThat(objects.getObjects()).containsExactlyElementsOf(context.getObjects());
        assertThat(this.codec.objects(context)).first().satisfies(entry -> assertThat(entry)
                .containsEntry("type", RequirementsDocument.class.getName())
                .containsEntry("value", "{\"text\":\"Charge the card.\"}"));
    }

    @Test
    void aStoredTypeOutsideTheFactoryOrMissingFromThisBuildIsRefused() {
        assertThatThrownBy(() -> this.codec.context("billing", 1,
                List.of(Map.of("type", "java.net.URL", "value", "\"http://example.com\""))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("A context holds a java.net.URL, which is not a factory type");
        assertThatThrownBy(() -> this.codec.context("billing", 1,
                List.of(Map.of("type", "com.davidparry.factory.Gone", "value", "{}"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("A context holds a com.davidparry.factory.Gone, which this build does not have")
                .hasCauseInstanceOf(ClassNotFoundException.class);
    }

    @Test
    void aContextKeepsItsObjectsInOrderAndCountsItsVersions() {
        FactoryContext context = FactoryContext.empty("billing");
        context.addObject("first");
        context.bind("ignored", "second");
        InMemoryBlackboard blackboard = new InMemoryBlackboard();

        context.populate(blackboard);

        assertThat(context.version()).isZero();
        assertThat(context.saved().version()).isEqualTo(1);
        assertThat(context.getObjects()).containsExactly("first", "second");
        assertThat(blackboard.getObjects()).containsExactly("first", "second");
        assertThat(context).hasToString("FactoryContext(id=billing, version=0, objects=2)");
        assertThat(FactoryContext.of(context, 9)).isSameAs(context);
        assertThat(FactoryContext.of(embabelContext("other", List.of("x")), 3)).satisfies(converted -> {
            assertThat(converted.version()).isEqualTo(3);
            assertThat(converted.getObjects()).containsExactly("x");
        });
        assertThat(new FactoryContext("billing", 0, null).getObjects()).isEmpty();
        assertThatThrownBy(() -> new FactoryContext("billing", -1, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A context's version starts at 0, not -1");
    }

    @Test
    void theInMemoryContextsSaveOnlyAtTheVersionTheyWereReadAt() {
        InMemoryContexts contexts = new InMemoryContexts();

        Context created = contexts.create();
        Context billing = contexts.createWithId("billing");
        FactoryContext read = (FactoryContext) contexts.findById("billing");
        read.addObject("an answer");
        FactoryContext saved = (FactoryContext) contexts.save(read);

        assertThat(contexts.findById(created.getId())).isNotNull();
        assertThat(((FactoryContext) billing).version()).isEqualTo(1);
        assertThat(saved.version()).isEqualTo(2);
        assertThat(contexts.findById("billing").getObjects()).containsExactly("an answer");
        assertThatThrownBy(() -> contexts.createWithId("billing")).isInstanceOf(ContextConflictException.class);
        assertThatThrownBy(() -> contexts.save(read)).isInstanceOf(ContextConflictException.class)
                .hasMessage("Context billing moved past version 1");
        assertThat(contexts.save(embabelContext("billing", List.of("replaced"))).getObjects())
                .containsExactly("replaced");
        assertThat(contexts.findById("missing")).isNull();

        contexts.delete(billing);

        assertThat(contexts.findById("billing")).isNull();
    }

    @Test
    void anUpdateReadsTheContextAgainWhenAnotherWriterSavedItFirst() {
        InMemoryContexts contexts = new InMemoryContexts();
        Racing racing = new Racing(contexts, 1);

        ContextUpdates.update(racing, "billing", context -> {
            context.addObject("mine");
            return true;
        });
        ContextUpdates.update(racing, "billing", context -> false);

        assertThat(contexts.findById("billing").getObjects()).containsExactly("theirs", "mine");
        assertThat(racing.saves.get()).isEqualTo(2);
    }

    @Test
    void anUpdateThatKeepsLosingGivesUp() {
        InMemoryContexts contexts = new InMemoryContexts();

        assertThatThrownBy(() -> ContextUpdates.update(new Racing(contexts, ContextUpdates.TRIES), "billing",
                context -> {
                    context.addObject("mine");
                    return true;
                })).isInstanceOf(ContextConflictException.class);
        assertThatThrownBy(() -> ContextUpdates.replace(new Racing(contexts, ContextUpdates.TRIES), "billing",
                List.of("only"))).isInstanceOf(ContextConflictException.class);
    }

    @Test
    void aReplaceKeepsOnlyTheNewObjects() {
        InMemoryContexts contexts = new InMemoryContexts();
        contexts.createWithId("billing");
        Racing racing = new Racing(contexts, 1);

        Context replaced = ContextUpdates.replace(racing, "billing", List.of("only"));

        assertThat(replaced.getObjects()).containsExactly("only");
        assertThat(ContextUpdates.replace(contexts, "missing", List.of("only"))).isNull();
    }

    @Test
    void aBackendFailureNamesTheContextAndKeepsItsCause() {
        IllegalStateException reset = new IllegalStateException("connection reset");
        CheckedContexts checked = new CheckedContexts(failing(reset));
        Context billing = FactoryContext.empty("billing");

        assertThatThrownBy(checked::create).hasMessage("A new memory context could not be written (IllegalStateException)")
                .hasCause(reset);
        assertThatThrownBy(() -> checked.createWithId("billing"))
                .hasMessageStartingWith("Memory context 'billing' could not be written");
        assertThatThrownBy(() -> checked.save(billing)).hasMessageStartingWith("Memory context 'billing' could not be written");
        assertThatThrownBy(() -> checked.findById("billing")).hasMessageStartingWith("Memory context 'billing' could not be read");
        assertThatThrownBy(() -> checked.delete(billing))
                .hasMessageStartingWith("Memory context 'billing' could not be deleted");

        ContextConflictException moved = new ContextConflictException("billing", 1);
        assertThatThrownBy(() -> new CheckedContexts(failing(moved)).save(billing)).isSameAs(moved);

        CheckedContexts working = new CheckedContexts(new InMemoryContexts());
        Context created = working.createWithId("billing");
        assertThat(working.create()).isNotNull();
        assertThat(working.save(working.findById("billing"))).isNotNull();
        working.delete(created);
        assertThat(working.findById("billing")).isNull();
    }

    private static Context embabelContext(String id, List<Object> objects) {
        Context context = mock(Context.class);
        when(context.getId()).thenReturn(id);
        when(context.getObjects()).thenReturn(objects);
        return context;
    }

    private static ContextRepository failing(RuntimeException failure) {
        return new ContextRepository() {

            @Override
            public Context create() {
                throw failure;
            }

            @Override
            public Context createWithId(String id) {
                throw failure;
            }

            @Override
            public Context save(Context context) {
                throw failure;
            }

            @Override
            public Context findById(String id) {
                throw failure;
            }

            @Override
            public void delete(Context context) {
                throw failure;
            }
        };
    }

    /** Contexts another writer saves to just before each of the first {@code races} saves. */
    private static final class Racing implements ContextRepository {

        private final InMemoryContexts contexts;

        private final int races;

        final AtomicInteger saves = new AtomicInteger();

        Racing(InMemoryContexts contexts, int races) {
            this.contexts = contexts;
            this.races = races;
        }

        @Override
        public Context create() {
            return this.contexts.create();
        }

        @Override
        public Context createWithId(String id) {
            return this.contexts.createWithId(id);
        }

        @Override
        public Context save(Context context) {
            if (this.saves.getAndIncrement() < this.races) {
                ContextUpdates.update(this.contexts, context.getId(), theirs -> {
                    theirs.addObject("theirs");
                    return true;
                });
            }
            return this.contexts.save(context);
        }

        @Override
        public Context findById(String id) {
            return this.contexts.findById(id);
        }

        @Override
        public void delete(Context context) {
            this.contexts.delete(context);
        }
    }
}
