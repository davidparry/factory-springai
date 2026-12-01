package com.davidparry.factory.adapter.aws;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.ContextRepositoryContract;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class DynamoContextRepositoryIT extends ContextRepositoryContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    private DynamoMemoryTables tables;

    @Override
    protected ContextRepository newRepository() {
        this.tables = this.opened.add(FlociAws.freshTables());
        return new DynamoContextRepository(this.tables);
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }

    @Test
    void aSaveLargerThanOneTransactionKeepsEveryEntryInOrder() {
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
        assertThat(this.tables.query(this.tables.contexts(), "context", BILLING.value(), "G#")).hasSize(1);
    }

    @Test
    void anAdditionOverATransactionsWritesIsRefusedAndAddsNothing() {
        ContextRepository repository = newRepository();
        List<ContextEntry> learned = IntStream.range(0, 100).mapToObj(i -> answer("SECRET_ANSWER-" + i)).toList();

        assertThatIllegalArgumentException().isThrownBy(() -> repository.addEntries(BILLING, learned))
                .withMessageContaining(BILLING.value())
                .withMessageContaining("at most 100")
                .withMessageNotContaining("SECRET_ANSWER");
        assertThat(repository.findById(BILLING)).isEmpty();
    }

    @Test
    void anEntryOverAnItemsSizeIsRefusedBeforeASaveWritesAnything() {
        ContextRepository repository = newRepository();
        MemoryContext context = repository.createWithId(BILLING);
        context.add(answer("Q: currency? A: EUR"));
        repository.save(context);
        context.add(answer("SECRET_ANSWER" + "x".repeat(DynamoMemoryTables.MAX_ITEM_BYTES)));

        assertThatIllegalArgumentException().isThrownBy(() -> repository.save(context))
                .withMessageContaining(BILLING.value())
                .withMessageContaining("at most 400 KB")
                .withMessageNotContaining("SECRET_ANSWER");
        assertThat(repository.findById(BILLING).orElseThrow().entries()).hasSize(1);
        assertThat(this.tables.query(this.tables.contexts(), "context", BILLING.value(), "G#")).hasSize(1);
    }
}
