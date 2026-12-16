package com.davidparry.factory.specmcp.rules;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.Words;

/**
 * The identity of a piece of wording: sixteen hex digits of SHA-256 over the text with its whitespace
 * collapsed. An acceptance, a proposal and a decomposition each record one, and a wording that changes in
 * meaning no longer matches what was recorded; one that only changes in spacing still does.
 */
public final class Fingerprints {

    private static final HexFormat HEX = HexFormat.of();

    private Fingerprints() {
    }

    /** The fingerprint of {@code text}. */
    public static String of(String text) {
        byte[] digest = digest("SHA-256").digest(Words.collapse(text).getBytes(StandardCharsets.UTF_8));
        return HEX.formatHex(digest, 0, 8);
    }

    /** The fingerprint of a wording: its title, story and criteria, one a line. */
    public static String wording(String title, String story, List<String> criteria) {
        StringBuilder text = new StringBuilder(title).append('\n').append(story);
        criteria.forEach(criterion -> text.append('\n').append(criterion));
        return of(text.toString());
    }

    /** The fingerprint of what {@code requirement} says, and nothing about its files or its acceptance. */
    public static String of(Requirement requirement) {
        return wording(requirement.title, requirement.story, requirement.acceptanceCriteria);
    }

    static MessageDigest digest(String algorithm) {
        try {
            return MessageDigest.getInstance(algorithm);
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("This JVM has no " + algorithm, ex);
        }
    }
}
