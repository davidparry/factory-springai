package com.davidparry.factory.contract;

import java.util.UUID;

/**
 * Fresh names for queues, topics, buckets, keys and secrets, so tests sharing one emulator never
 * read each other's data. A test names each thing it writes with {@link #unique}, such as
 * {@code unique("queue")}, rather than a fixed name. Lower-case letters, digits and dashes suit every
 * backend's naming rules.
 */
public final class ContractNames {

    private ContractNames() {
    }

    /** The prefix, a dash and eight hex digits of a random UUID, such as {@code queue-3f2a9c1d}. */
    public static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
