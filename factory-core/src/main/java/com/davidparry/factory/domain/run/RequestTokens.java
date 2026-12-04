package com.davidparry.factory.domain.run;

import java.util.Objects;
import java.util.Optional;

/**
 * Issues the ids and link tokens of a person's requests, and hashes a token the way the link index
 * stores it. Ids reach the domain from here because domain code may not draw random ids itself.
 */
public interface RequestTokens {

    /** A fresh request id, and a fresh link token with its hash. */
    Issued issue();

    /** A fresh link token, and its hash, for a request that already has an id. */
    Issued reissue(String request);

    /**
     * The hash the link index keeps for {@code token}; empty when {@code token} is not one this port
     * could have issued, which a caller answers exactly as it answers an unknown one.
     */
    Optional<String> hash(String token);

    /**
     * A request id and the token of a link to it. The token is never stored: it reaches the person
     * in the link and nowhere else.
     *
     * @param hash the SHA-256 of the token, in lowercase hex
     */
    record Issued(String request, String token, String hash) {

        public Issued {
            Objects.requireNonNull(request, "request");
            Objects.requireNonNull(token, "token");
            Objects.requireNonNull(hash, "hash");
        }

        /** Leaves the token out. */
        @Override
        public String toString() {
            return "Issued[request=" + this.request + "]";
        }
    }
}
