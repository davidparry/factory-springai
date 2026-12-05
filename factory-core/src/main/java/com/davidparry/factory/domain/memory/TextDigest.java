package com.davidparry.factory.domain.memory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * The SHA-256 of a text or of bytes, in lowercase hex: how the factory keys what it has seen, such
 * as a screened prompt, a request's token, a context entry's content or an intake delivery, without
 * keeping the text itself.
 */
public final class TextDigest {

    private TextDigest() {
    }

    /** The SHA-256 of {@code text}'s UTF-8 bytes. */
    public static String sha256(String text) {
        return sha256(text.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(byte[] bytes) {
        return digest("SHA-256", bytes);
    }

    static String digest(String algorithm, byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(bytes));
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("This JVM has no " + algorithm, ex);
        }
    }
}
