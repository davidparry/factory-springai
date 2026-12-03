package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MemoryPropertiesTest {

    @Test
    void eventPayloadsAreLeftOutUnlessTurnedOn() {
        assertThat(new MemoryProperties(null).includeEventPayload()).isFalse();
        assertThat(new MemoryProperties(new MemoryProperties.Events(null)).includeEventPayload()).isFalse();
        assertThat(new MemoryProperties(new MemoryProperties.Events(false)).includeEventPayload()).isFalse();
        assertThat(new MemoryProperties(new MemoryProperties.Events(true)).includeEventPayload()).isTrue();
    }
}
