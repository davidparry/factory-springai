package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * A link issued for a request, kept on the run's blackboard beside the {@link HumanRequest}. The
 * newest link of a request is its current one; issuing another makes the older ones stop working.
 *
 * @param request the request's id
 * @param hash the SHA-256 of the link's token, in lowercase hex
 */
public record HumanLink(String request, String hash, long issuedAtMillis) {

    public HumanLink {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(hash, "hash");
        if (issuedAtMillis < 0) {
            throw new IllegalArgumentException("A link needs an issue time");
        }
    }
}
