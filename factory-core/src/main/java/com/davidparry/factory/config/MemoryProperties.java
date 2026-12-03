package com.davidparry.factory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.memory}: whether board events carry each object's payload. Which backend holds
 * runs, contexts and long-term memory is chosen by {@code BackendSelection}, not here.
 *
 * @param events what board-event publishers send
 */
@ConfigurationProperties("factory.memory")
public record MemoryProperties(Events events) {

    /** Whether board events carry each object's payload; off unless set, since payloads hold requirement text. */
    public boolean includeEventPayload() {
        return this.events != null && Boolean.TRUE.equals(this.events.includePayload());
    }

    /** @param includePayload whether each event carries the object's payload */
    public record Events(Boolean includePayload) {
    }
}
