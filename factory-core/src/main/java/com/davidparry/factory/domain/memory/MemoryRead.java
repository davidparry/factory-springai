package com.davidparry.factory.domain.memory;

import java.util.Objects;

/**
 * One slice an agent draws into its prompt before the call, how much of it, how much it matters
 * when memory overflows the budget, and which of its entries are kept first.
 */
public record MemoryRead(MemoryId slice, ReadMode mode, ReadPriority priority, ReadOrder order) {

    public MemoryRead {
        Objects.requireNonNull(slice, "slice");
        Objects.requireNonNull(mode, "mode");
        priority = priority == null ? ReadPriority.PREFERRED : priority;
        order = order == null ? ReadOrder.NEWEST_FIRST : order;
    }

    public MemoryRead(MemoryId slice, ReadMode mode) {
        this(slice, mode, ReadPriority.PREFERRED, ReadOrder.NEWEST_FIRST);
    }

    public static MemoryRead latest(MemoryId slice) {
        return new MemoryRead(slice, ReadMode.LATEST);
    }

    public static MemoryRead all(MemoryId slice) {
        return new MemoryRead(slice, ReadMode.ALL);
    }

    public MemoryRead withPriority(ReadPriority priority) {
        return new MemoryRead(this.slice, this.mode, priority, this.order);
    }

    public MemoryRead withOrder(ReadOrder order) {
        return new MemoryRead(this.slice, this.mode, this.priority, order);
    }
}
