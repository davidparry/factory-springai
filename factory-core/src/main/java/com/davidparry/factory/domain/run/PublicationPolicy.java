package com.davidparry.factory.domain.run;

import java.util.List;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * Which contexts a run adds what it learned to. A run reads every context its request names; where
 * it writes is decided apart from that, so a run can read a shared context without writing to it.
 * {@link #everyContext()} is the default: a run writes to every context it reads, as runs always
 * have. With {@code factory.memory.v2.publication.enabled}, {@link #requested()} writes only to the
 * contexts the request names in {@link RunRequest#publishTo()}.
 */
@FunctionalInterface
public interface PublicationPolicy {

    /** The contexts a run that reads {@code contexts} and asked to publish to {@code requested} writes to. */
    List<ContextId> targets(List<ContextId> contexts, List<ContextId> requested);

    /** Every context the run reads, whatever it asked to publish to. */
    static PublicationPolicy everyContext() {
        return (contexts, requested) -> List.copyOf(contexts);
    }

    /** Only the contexts the run asked to publish to, read or not; none when it asked for none. */
    static PublicationPolicy requested() {
        return (contexts, requested) -> List.copyOf(requested);
    }
}
