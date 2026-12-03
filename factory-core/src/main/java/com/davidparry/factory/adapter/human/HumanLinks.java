package com.davidparry.factory.adapter.human;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.ContextUpdates;
import com.davidparry.factory.adapter.memory.FactoryContext;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.LinkTarget;

/**
 * The index that lets a link's token find its request: the Embabel context
 * {@code human-link-<sha256>} holds a {@link LinkTarget}, then the link's {@link HumanDelivery}
 * records. Every backend's context repository keeps them. Only the token's hash is ever stored.
 */
public final class HumanLinks {

    /** The prefix of every link's index context. */
    public static final String PREFIX = "human-link-";

    private final ContextRepository contexts;

    public HumanLinks(ContextRepository contexts) {
        this.contexts = Objects.requireNonNull(contexts, "contexts");
    }

    /** The index context of the link whose token hashes to {@code hash}. */
    public static String context(String hash) {
        return PREFIX + Objects.requireNonNull(hash, "hash");
    }

    /**
     * Starts the index of a new link. A hash that somehow has an index already is refused rather than
     * pointed somewhere else.
     */
    public void create(String hash, WorkId run, String request) {
        FactoryContext index = FactoryContext.empty(context(hash));
        index.addObject(new LinkTarget(run.value(), request));
        this.contexts.save(index);
    }

    /** The work and request the link with {@code hash} answers, if it was issued. */
    public Optional<LinkTarget> target(String hash) {
        Context index = this.contexts.findById(context(hash));
        return index == null ? Optional.empty() : Optional.ofNullable(index.last(LinkTarget.class));
    }

    /** Records how a notice went for one inbox, on the index context {@code linkWork} names. */
    public void delivered(WorkId linkWork, HumanDelivery delivery) {
        ContextUpdates.update(this.contexts, linkWork.value(), index -> {
            index.addObject(delivery);
            return true;
        });
    }

    /** Every delivery recorded for the link with {@code hash}, oldest first. */
    public List<HumanDelivery> deliveries(String hash) {
        Context index = this.contexts.findById(context(hash));
        return index == null ? List.of() : index.getObjects().stream()
                .filter(HumanDelivery.class::isInstance)
                .map(HumanDelivery.class::cast)
                .toList();
    }
}
