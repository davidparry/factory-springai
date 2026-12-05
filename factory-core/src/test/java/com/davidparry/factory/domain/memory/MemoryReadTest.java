package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MemoryReadTest {

    @Test
    void aReadThatNamesNoPriorityOrOrderIsPreferredAndNewestFirst() {
        MemoryRead read = new MemoryRead(MemoryId.PRIOR_QA, ReadMode.ALL, null, null);

        assertThat(read.priority()).isEqualTo(ReadPriority.PREFERRED);
        assertThat(read.order()).isEqualTo(ReadOrder.NEWEST_FIRST);
        assertThat(read).isEqualTo(MemoryRead.all(MemoryId.PRIOR_QA));
    }

    @Test
    void aPriorityOrAnOrderChangesOnlyItself() {
        MemoryRead read = MemoryRead.latest(MemoryId.DECISIONS);

        assertThat(read.withPriority(ReadPriority.REQUIRED))
                .isEqualTo(new MemoryRead(MemoryId.DECISIONS, ReadMode.LATEST, ReadPriority.REQUIRED,
                        ReadOrder.NEWEST_FIRST));
        assertThat(read.withOrder(ReadOrder.OLDEST_FIRST))
                .isEqualTo(new MemoryRead(MemoryId.DECISIONS, ReadMode.LATEST, ReadPriority.PREFERRED,
                        ReadOrder.OLDEST_FIRST));
    }
}
