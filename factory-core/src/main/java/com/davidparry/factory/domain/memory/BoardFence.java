package com.davidparry.factory.domain.memory;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

/**
 * A pass's authority to write one work board. The token must still be on that board when
 * the write's expected head is used. A takeover between the token read and mutation changes
 * the same head, so the store's CAS refuses the mutation.
 */
public record BoardFence(WorkId work, String token) {

    // Same private slice as the lease log, but on the work board and with a different type.
    public static final MemoryId OWNER = MemoryId.PASS_LEASES;

    public static final String TYPE = "PassOwner";

    private static final ScopedValue<Scope> CURRENT = ScopedValue.newInstance();

    public <T> T during(Supplier<T> action) {
        return ScopedValue.where(CURRENT, new Scope(this, scope())).call(action::get);
    }

    public static boolean active(WorkId work) {
        return find(work) != null;
    }

    public static void check(MemoryStore memory, WorkId work) {
        BoardFence fence = find(work);
        if (fence != null) {
            fence.require(memory);
        }
    }

    private static @Nullable BoardFence find(WorkId work) {
        for (Scope current = scope(); current != null; current = current.outer()) {
            if (current.fence().work().equals(work)) {
                return current.fence();
            }
        }
        return null;
    }

    private static @Nullable Scope scope() {
        return CURRENT.isBound() ? CURRENT.get() : null;
    }

    public static List<MemoryEntry> append(MemoryStore memory, WorkId work, long head, Producer producer,
            List<NewEntry> entries) {
        check(memory, work);
        return memory.append(work, head, producer, entries);
    }

    public static MemoryEntry hide(MemoryStore memory, WorkId work, long head, long sequence) {
        check(memory, work);
        return memory.hide(work, head, sequence);
    }

    private void require(MemoryStore memory) {
        if (memory.latest(this.work, OWNER).filter(entry -> entry.type().equals(TYPE))
                .map(MemoryEntry::payload).filter(this.token::equals).isEmpty()) {
            throw new Lost(this.work);
        }
    }

    /**
     * Binds a pass's board writer without changing what callers outside the pass can write.
     * Reads (including optimized backend slice reads) retain the original store's semantics.
     */
    public static MemoryStore writes(MemoryStore memory) {
        return new MemoryStore() {
            @Override
            public long head(WorkId work) {
                return memory.head(work);
            }

            @Override
            public List<MemoryEntry> append(WorkId work, long head, Producer producer, List<NewEntry> entries) {
                return BoardFence.append(memory, work, head, producer, entries);
            }

            @Override
            public MemoryEntry hide(WorkId work, long head, long sequence) {
                return BoardFence.hide(memory, work, head, sequence);
            }

            @Override
            public List<MemoryEntry> history(WorkId work) {
                return memory.history(work);
            }

            @Override
            public List<MemoryEntry> visible(WorkId work, MemoryId slice) {
                return memory.visible(work, slice);
            }

            @Override
            public Optional<MemoryEntry> latest(WorkId work, MemoryId slice) {
                return memory.latest(work, slice);
            }
        };
    }

    public static final class Lost extends IllegalStateException {

        public Lost(WorkId work) {
            super("The pass no longer owns work " + work);
        }
    }

    private record Scope(BoardFence fence, @Nullable Scope outer) {
    }
}
