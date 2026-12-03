package com.davidparry.factory.adapter.llm;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The models a failed call put on cooldown in this process, and until when. A model on cooldown is
 * passed over while another of the role's models can take the call.
 */
public final class ModelCooldowns {

    private final Clock clock;

    private final Duration length;

    private final Map<String, Instant> until = new ConcurrentHashMap<>();

    public ModelCooldowns(Clock clock, Duration length) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.length = Objects.requireNonNull(length, "length");
        if (length.isNegative()) {
            throw new IllegalArgumentException("A cooldown cannot be negative");
        }
    }

    /** Puts {@code model} on cooldown from now. */
    public void cool(String model) {
        this.until.put(model, this.clock.instant().plus(this.length));
    }

    /** Whether {@code model} is on cooldown now. */
    public boolean cooling(String model) {
        Instant ends = this.until.get(model);
        return ends != null && this.clock.instant().isBefore(ends);
    }
}
