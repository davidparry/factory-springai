package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * The first entry of a link's index work: which work and request the link answers. The index work
 * is named after the hash of the link's token, so the token finds its request without a list of
 * works.
 */
public record LinkTarget(String work, String request) {

    public LinkTarget {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(request, "request");
    }
}
