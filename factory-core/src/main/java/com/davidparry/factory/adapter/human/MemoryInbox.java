package com.davidparry.factory.adapter.human;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanNotice;

/**
 * Keeps notices in this process, links included, for the local profile and the tests. Every
 * {@code memory} inbox writes to the one {@link Deliveries} the application holds.
 */
public final class MemoryInbox implements Inbox {

    private final String name;

    private final Set<String> events;

    private final Deliveries deliveries;

    MemoryInbox(String name, Set<String> events, Deliveries deliveries) {
        this.name = Objects.requireNonNull(name, "name");
        this.events = Set.copyOf(events);
        this.deliveries = Objects.requireNonNull(deliveries, "deliveries");
    }

    @Override
    public String name() {
        return this.name;
    }

    @Override
    public String type() {
        return "memory";
    }

    @Override
    public boolean hears(String event) {
        return this.events.contains(event);
    }

    @Override
    public Attempt send(HumanNotice notice, String delivery) {
        this.deliveries.add(new Delivered(this.name, notice));
        return new Attempt.Sent();
    }

    /** One notice as a memory inbox kept it. */
    public record Delivered(String inbox, HumanNotice notice) {
    }

    /** What every memory inbox in this process has kept, oldest first. */
    public static final class Deliveries {

        private final List<Delivered> kept = new ArrayList<>();

        public synchronized void add(Delivered delivered) {
            this.kept.add(Objects.requireNonNull(delivered, "delivered"));
        }

        public synchronized List<Delivered> all() {
            return List.copyOf(this.kept);
        }

        /** The newest link sent for {@code work}. */
        public synchronized Optional<String> link(WorkId work) {
            for (int i = this.kept.size() - 1; i >= 0; i--) {
                HumanNotice notice = this.kept.get(i).notice();
                if (notice.work().equals(work) && !notice.link().isEmpty()) {
                    return Optional.of(notice.link());
                }
            }
            return Optional.empty();
        }

        public synchronized void clear() {
            this.kept.clear();
        }
    }
}
