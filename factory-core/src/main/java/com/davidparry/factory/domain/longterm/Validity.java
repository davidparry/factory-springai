package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.Objects;

/**
 * When a proposition held: from when it was stated until it was superseded, revoked or
 * contradicted.
 *
 * @param to null while it still holds
 */
public record Validity(Instant from, Instant to) {

    public Validity {
        Objects.requireNonNull(from, "from");
        if (to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("A proposition cannot stop holding before it starts");
        }
    }

    public static Validity since(Instant from) {
        return new Validity(from, null);
    }

    /** Closed at {@code at}, never before it started; a closed validity stays as it was. */
    public Validity closedAt(Instant at) {
        Objects.requireNonNull(at, "at");
        if (this.to != null) {
            return this;
        }
        return new Validity(this.from, at.isBefore(this.from) ? this.from : at);
    }
}
