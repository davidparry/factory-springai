package com.davidparry.factory.domain.improvement;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Every finding, kept on a board of its own, {@link #WORK}, so it lasts wherever the board does.
 * Each change appends the finding anew, and the newest entry of an id is its state.
 */
public final class FindingStore {

    public static final WorkId WORK = new WorkId("factory-findings");

    public static final MemoryId SLICE = new MemoryId("findings");

    static final int TRIES = 5;

    private static final Producer PRODUCER = Producer.source("findings");

    private final MemoryStore memory;

    private final MemoryCodec codec;

    public FindingStore(MemoryStore memory, MemoryCodec codec) {
        this.memory = memory;
        this.codec = codec;
    }

    /** The memory the findings are kept in, so a run's own board can be read from it. */
    public MemoryStore memory() {
        return this.memory;
    }

    /** The codec the findings are written with. */
    public MemoryCodec codec() {
        return this.codec;
    }

    /** Every finding, the most urgent first. */
    public List<Finding> all() {
        return current().values().stream().sorted(Comparator.comparingInt(Finding::priority)).toList();
    }

    /** Keeps {@code finding}, or counts it again when it is already held. */
    public Finding report(Finding finding) {
        return write(held -> Optional.ofNullable(held.get(finding.id())).map(old -> old.again(finding))
                .orElse(finding));
    }

    /** Moves the finding {@code id} to {@code status}; empty when there is none. */
    public Optional<Finding> move(String id, Finding.Status status) {
        if (!current().containsKey(id)) {
            return Optional.empty();
        }
        return Optional.of(write(held -> held.get(id).moved(status)));
    }

    /**
     * {@code source} looked at {@code area} of {@code scope} again in {@code work} and found
     * {@code found}. A finding it made there before and no longer makes is verified.
     */
    public void reassess(String scope, String area, String source, List<Finding> found) {
        found.forEach(this::report);
        List<String> still = found.stream().map(Finding::id).toList();
        all().stream().filter(held -> held.scope().equals(scope) && held.area().equals(area)
                && held.source().equals(source) && held.status() != Finding.Status.VERIFIED
                && !still.contains(held.id()))
                .forEach(held -> move(held.id(), Finding.Status.VERIFIED));
    }

    /** As {@link #reassess}, over every area {@code source} looked at in {@code scope}. */
    public void reassessAll(String scope, String source, List<Finding> found) {
        found.forEach(this::report);
        List<String> still = found.stream().map(Finding::id).toList();
        all().stream().filter(held -> held.scope().equals(scope) && held.source().equals(source)
                && held.status() != Finding.Status.VERIFIED && !still.contains(held.id()))
                .forEach(held -> move(held.id(), Finding.Status.VERIFIED));
    }

    private Map<String, Finding> current() {
        Map<String, Finding> held = new LinkedHashMap<>();
        this.memory.visible(WORK, SLICE).forEach(entry -> {
            Finding finding = this.codec.decode(entry, Finding.class);
            held.put(finding.id(), finding);
        });
        return held;
    }

    private Finding write(Function<Map<String, Finding>, Finding> change) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            long head = this.memory.head(WORK);
            Finding next = change.apply(current());
            try {
                this.memory.append(WORK, head, PRODUCER, List.of(this.codec.entry(SLICE, next)));
                return next;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }
}
