package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * The first object in a link's index context: which work and request the link answers. The index
 * context is named after the hash of the link's token, so the token finds its request without a
 * list of works.
 */
public record LinkTarget(String work, String request) {

    public LinkTarget {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(request, "request");
    }
}
