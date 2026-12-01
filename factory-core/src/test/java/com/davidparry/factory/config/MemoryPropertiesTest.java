package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MemoryPropertiesTest {

    @Test
    void eventPayloadsAreLeftOutUnlessTurnedOn() {
        assertThat(events(null).includeEventPayload()).isFalse();
        assertThat(events(new MemoryProperties.Events(null)).includeEventPayload()).isFalse();
        assertThat(events(new MemoryProperties.Events(false)).includeEventPayload()).isFalse();
        assertThat(events(new MemoryProperties.Events(true)).includeEventPayload()).isTrue();
    }

    private static MemoryProperties events(MemoryProperties.Events events) {
        return new MemoryProperties(null, null, null, events);
    }
}
