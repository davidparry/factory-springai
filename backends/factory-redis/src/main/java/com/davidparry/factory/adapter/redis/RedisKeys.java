package com.davidparry.factory.adapter.redis;

import java.util.Objects;

/**
 * Redis key names, each starting with the configured prefix. Every key for one work, context or
 * spend key carries that id as its hash tag, so a Redis cluster keeps them in one slot and one
 * script can touch them all.
 */
final class RedisKeys {

    private final String prefix;

    RedisKeys(String prefix) {
        Objects.requireNonNull(prefix, "prefix");
        if (prefix.isBlank() || prefix.contains("{") || prefix.contains("}")) {
            throw new IllegalArgumentException("A Redis key prefix needs text and no braces, not '" + prefix + "'");
        }
        this.prefix = prefix;
    }

    /** One part of what a snapshot, context, spend or propositions key keeps, such as the latest snapshot. */
    String tagged(String kind, String id, String part) {
        return this.prefix + ":" + kind + ":{" + id + "}:" + part;
    }

    /** A key shared by everything of one kind. */
    String shared(String kind, String part) {
        return this.prefix + ":" + kind + ":" + part;
    }
}
