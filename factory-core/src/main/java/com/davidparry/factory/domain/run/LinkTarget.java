package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * The first entry of a link's index work: which work and request the link answers, and who it was
 * issued to. The index work is named after the hash of the link's token, so the token finds its
 * request without a list of works.
 *
 * @param holder the link's {@link HumanLink#holder()}; empty on a link from before links had holders
 */
public record LinkTarget(String work, String request, String holder) {

    public LinkTarget {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(request, "request");
        holder = holder == null ? "" : holder;
    }
}
