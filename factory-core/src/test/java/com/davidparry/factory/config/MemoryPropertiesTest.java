package com.davidparry.factory.config;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.memory.CompactSettings;
import com.davidparry.factory.domain.memory.MemoryId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MemoryPropertiesTest {

    @Test
    void eventPayloadsAreLeftOutUnlessTurnedOn() {
        assertThat(events(null).includeEventPayload()).isFalse();
        assertThat(events(new MemoryProperties.Events(null)).includeEventPayload()).isFalse();
        assertThat(events(new MemoryProperties.Events(false)).includeEventPayload()).isFalse();
        assertThat(events(new MemoryProperties.Events(true)).includeEventPayload()).isTrue();
    }

    @Test
    void unsetBlocksAndUnsetKeysTakeTheDefaults() {
        MemoryProperties none = new MemoryProperties(null, null, null, null);
        MemoryProperties blank = new MemoryProperties(new MemoryProperties.Context(null),
                new MemoryProperties.LongTerm(null, null, null, null, null, null, null, null),
                new MemoryProperties.Compact(null, null, null), null);

        for (MemoryProperties properties : List.of(none, blank)) {
            assertThat(properties.contextWindowSize()).isEqualTo(InMemoryContextRepository.DEFAULT_WINDOW_SIZE);
            assertThat(properties.longTermSettings()).isEqualTo(LongTermSettings.defaults());
            assertThat(properties.compactSettings()).isEqualTo(CompactSettings.defaults());
        }
    }

    @Test
    void setKeysAreKept() {
        MemoryProperties set = new MemoryProperties(new MemoryProperties.Context(7),
                new MemoryProperties.LongTerm(0.4, 0.1, 0.02, 0.9, 0.6, 9, 0.7, 4),
                new MemoryProperties.Compact(List.of("prior-qa"), 3000, 900), null);

        assertThat(set.contextWindowSize()).isEqualTo(7);
        assertThat(set.longTermSettings()).isEqualTo(new LongTermSettings(0.4, 0.1, 0.02, 0.9, 0.6, 9, 0.7, 4));
        assertThat(set.compactSettings()).isEqualTo(new CompactSettings(List.of(MemoryId.PRIOR_QA), 3000, 900));
    }

    @Test
    void aSliceARunNeedsWholeCannotBeConfiguredForCompaction() {
        MemoryProperties attempts = new MemoryProperties(null, null,
                new MemoryProperties.Compact(List.of("prior-qa", "attempts"), null, null), null);

        assertThatIllegalArgumentException().isThrownBy(attempts::compactSettings)
                .withMessageStartingWith("The attempts slice cannot be compacted");
    }

    private static MemoryProperties events(MemoryProperties.Events events) {
        return new MemoryProperties(null, null, null, events);
    }
}
