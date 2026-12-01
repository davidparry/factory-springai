package com.davidparry.factory.adapter.azure;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.ContextRepositoryContract;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CosmosContextRepositoryIT extends ContextRepositoryContract {

    private CosmosMemoryContainers containers;

    @Override
    protected ContextRepository newRepository() {
        this.containers = FlociAzure.freshContainers();
        return new CosmosContextRepository(this.containers);
    }

    @Test
    void aSaveLargerThanOneBatchKeepsEveryEntryInOrder() {
        ContextRepository repository = newRepository();
        MemoryContext context = repository.createWithId(BILLING);
        IntStream.range(0, 150).forEach(i -> context.add(answer("Q: %d? A: yes".formatted(i))));

        repository.save(context);

        assertThat(repository.findById(BILLING).orElseThrow().entries()).extracting(ContextEntry::payload)
                .hasSize(150)
                .startsWith("Q: 0? A: yes", "Q: 1? A: yes")
                .endsWith("Q: 149? A: yes");
    }

    @Test
    void aSaveReplacesTheEntriesAndBindingsAndRemovesTheOldOnes() {
        ContextRepository repository = newRepository();
        MemoryContext first = repository.createWithId(BILLING);
        first.add(answer("Q: currency? A: EUR"));
        first.add(answer("Q: scope? A: invoices"));
        first.bind("currency", answer("Q: currency? A: EUR"));
        repository.save(first);
        MemoryContext second = new MemoryContext(BILLING);
        second.add(answer("Q: currency? A: USD"));

        repository.save(second);

        MemoryContext found = repository.findById(BILLING).orElseThrow();
        assertThat(found.entries()).extracting(ContextEntry::payload).containsExactly("Q: currency? A: USD");
        assertThat(found.bindings()).isEmpty();
        assertThat(storedEntries()).hasSize(1);
    }

    @Test
    void anAdditionOverABatchsOperationsIsRefusedAndAddsNothing() {
        ContextRepository repository = newRepository();
        List<ContextEntry> learned = IntStream.range(0, 100).mapToObj(i -> answer("SECRET_ANSWER-" + i)).toList();

        assertThatIllegalArgumentException().isThrownBy(() -> repository.addEntries(BILLING, learned))
                .withMessageContaining(BILLING.value())
                .withMessageContaining("at most 100")
                .withMessageNotContaining("SECRET_ANSWER");
        assertThat(repository.findById(BILLING)).isEmpty();
    }

    @Test
    void anEntryOverADocumentsSizeIsRefusedBeforeASaveWritesAnything() {
        ContextRepository repository = newRepository();
        MemoryContext context = repository.createWithId(BILLING);
        context.add(answer("Q: currency? A: EUR"));
        repository.save(context);
        context.add(answer("SECRET_ANSWER" + "x".repeat(CosmosMemoryContainers.MAX_DOCUMENT_BYTES)));

        assertThatIllegalArgumentException().isThrownBy(() -> repository.save(context))
                .withMessageContaining(BILLING.value())
                .withMessageContaining("at most 2 MB")
                .withMessageNotContaining("SECRET_ANSWER");
        assertThat(repository.findById(BILLING).orElseThrow().entries()).hasSize(1);
        assertThat(storedEntries()).hasSize(1);
    }

    @Test
    void aContextWhoseDatabaseIsGoneFailsNamingTheContextAndNotThePayload() {
        ContextRepository repository = new CosmosContextRepository(FlociAzure.missingContainers());
        MemoryContext context = new MemoryContext(BILLING);
        context.add(answer("SECRET_ANSWER"));

        assertThatIllegalStateException().isThrownBy(() -> repository.addEntries(BILLING, context.entries()))
                .withMessageContaining(BILLING.value())
                .withMessageNotContaining("SECRET_ANSWER");
        assertThatIllegalStateException().isThrownBy(() -> repository.save(context))
                .withMessageContaining(BILLING.value())
                .withMessageNotContaining("SECRET_ANSWER");
        assertThatIllegalStateException().isThrownBy(() -> repository.createWithId(BILLING))
                .withMessageContaining(BILLING.value());
        assertThatIllegalStateException().isThrownBy(() -> repository.findById(BILLING))
                .withMessageContaining(BILLING.value());
        assertThatIllegalStateException().isThrownBy(() -> repository.delete(context))
                .withMessageContaining(BILLING.value());
    }

    /** The entries and bindings stored for the context, of every generation. */
    private List<String> storedEntries() {
        return this.containers.query(this.containers.contexts(), BILLING.value(), String.class,
                "SELECT VALUE c.id FROM c WHERE c.kind != 'meta'");
    }
}
