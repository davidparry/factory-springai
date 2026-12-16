package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The index works that let a link's token find its request: {@code human-link-<sha256>} holds a
 * {@link LinkTarget}, then the link's {@link HumanDelivery} records. They are ordinary board works,
 * so every board backend keeps them. Run intake refuses work ids with this prefix.
 */
public final class HumanLinks {

    /** The prefix of every link's index work, which no run's work may start with. */
    public static final String PREFIX = "human-link-";

    /** The slice an index work keeps its target and deliveries in. */
    public static final MemoryId LINK = new MemoryId("human-link");

    static final Producer WRITER = Producer.source("human-links");

    private final MemoryStore memory;

    private final MemoryCodec codec;

    public HumanLinks(MemoryStore memory, MemoryCodec codec) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    /** The index work of the link whose token hashes to {@code hash}. */
    public static WorkId work(String hash) {
        return new WorkId(PREFIX + Objects.requireNonNull(hash, "hash"));
    }

    /** Whether {@code work} is a link's index work rather than a run's. */
    public static boolean reserved(WorkId work) {
        return work.value().startsWith(PREFIX);
    }

    /**
     * Starts the index work of a new link, issued to {@code holder}. It is written at head 0, so a
     * hash that somehow had an index already is refused with a conflict rather than pointed somewhere
     * else.
     */
    public void create(String hash, WorkId run, String request, String holder) {
        this.memory.append(work(hash), 0, WRITER,
                List.of(this.codec.entry(LINK, new LinkTarget(run.value(), request, holder))));
    }

    /** The work and request the link with {@code hash} answers, if it was issued. */
    public Optional<LinkTarget> target(String hash) {
        String type = this.codec.typeOf(LinkTarget.class);
        return this.memory.visible(work(hash), LINK).stream()
                .filter(entry -> entry.type().equals(type))
                .findFirst()
                .map(entry -> this.codec.decode(entry, LinkTarget.class));
    }

    /** Records how a notice went for one inbox. */
    public void delivered(WorkId linkWork, HumanDelivery delivery) {
        List<NewEntry> entries = List.of(this.codec.entry(LINK, delivery));
        MemoryConflictException last = null;
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            try {
                this.memory.append(linkWork, this.memory.head(linkWork), WRITER, entries);
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    /** Every delivery recorded for the link with {@code hash}, oldest first. */
    public List<HumanDelivery> deliveries(String hash) {
        String type = this.codec.typeOf(HumanDelivery.class);
        return this.memory.visible(work(hash), LINK).stream()
                .filter(entry -> entry.type().equals(type))
                .map(entry -> this.codec.decode(entry, HumanDelivery.class))
                .toList();
    }
}
