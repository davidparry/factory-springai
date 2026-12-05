package com.davidparry.factory.adapter.human;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.run.RequestTokens;

/**
 * Request ids and link tokens as random version 4 GUIDs, which {@link UUID#randomUUID()} draws from
 * a {@link java.security.SecureRandom}. Only the token's SHA-256 is kept; a token that is not a
 * version 4 GUID has no hash, so it is turned away before any lookup.
 */
public final class SecureRequestTokens implements RequestTokens {

    private static final Pattern GUID = Pattern
            .compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    @Override
    public Issued issue() {
        return reissue(UUID.randomUUID().toString());
    }

    @Override
    public Issued reissue(String request) {
        Objects.requireNonNull(request, "request");
        String token = UUID.randomUUID().toString();
        return new Issued(request, token, TextDigest.sha256(token));
    }

    @Override
    public Optional<String> hash(String token) {
        if (token == null) {
            return Optional.empty();
        }
        String guid = token.strip().toLowerCase(Locale.ROOT);
        return GUID.matcher(guid).matches() ? Optional.of(TextDigest.sha256(guid)) : Optional.empty();
    }
}
