package com.davidparry.factory.specmcp.catalog;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Text read the way the catalog's rules have always read it: whitespace is Unicode's White_Space set,
 * so a no-break space separates words and is trimmed, and a length is a count of UTF-8 bytes. Java's
 * own {@link String#strip()} and {@link String#length()} disagree on both, and an id, a fingerprint or
 * a title cut at a different place would no longer match what an earlier write recorded.
 */
public final class Words {

    private Words() {
    }

    /** Whether {@code codePoint} is in Unicode's White_Space set. */
    public static boolean isWhitespace(int codePoint) {
        return codePoint == ' ' || (codePoint >= 0x09 && codePoint <= 0x0D) || codePoint == 0x85 || codePoint == 0xA0
                || codePoint == 0x1680 || (codePoint >= 0x2000 && codePoint <= 0x200A) || codePoint == 0x2028
                || codePoint == 0x2029 || codePoint == 0x202F || codePoint == 0x205F || codePoint == 0x3000;
    }

    /** {@code text} without whitespace at either end. */
    public static String trim(String text) {
        return trimTrailing(trimLeading(text));
    }

    /** {@code text} without whitespace at its start. */
    public static String trimLeading(String text) {
        int start = 0;
        while (start < text.length() && isWhitespace(text.codePointAt(start))) {
            start += Character.charCount(text.codePointAt(start));
        }
        return text.substring(start);
    }

    /** {@code text} without whitespace at its end. */
    public static String trimTrailing(String text) {
        int end = text.length();
        while (end > 0 && isWhitespace(text.codePointBefore(end))) {
            end -= Character.charCount(text.codePointBefore(end));
        }
        return text.substring(0, end);
    }

    /**
     * The lines of {@code text}: split at each line feed, a carriage return before it dropped, and no empty
     * line after a final line feed.
     */
    public static List<String> lines(String text) {
        String[] parts = text.split("\n", -1);
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < parts.length - 1; i++) {
            lines.add(parts[i].endsWith("\r") ? parts[i].substring(0, parts[i].length() - 1) : parts[i]);
        }
        if (!parts[parts.length - 1].isEmpty()) {
            lines.add(parts[parts.length - 1]);
        }
        return lines;
    }

    /** Whether {@code text} holds nothing but whitespace. */
    public static boolean isBlank(String text) {
        return trim(text).isEmpty();
    }

    /** The words of {@code text}, split at every run of whitespace. */
    public static List<String> split(String text) {
        List<String> words = new ArrayList<>();
        int start = -1;
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
            boolean space = isWhitespace(text.codePointAt(i));
            if (space && start >= 0) {
                words.add(text.substring(start, i));
                start = -1;
            }
            else if (!space && start < 0) {
                start = i;
            }
        }
        if (start >= 0) {
            words.add(text.substring(start));
        }
        return words;
    }

    /** {@code text} with each run of whitespace made one space and none at either end. */
    public static String collapse(String text) {
        return String.join(" ", split(text));
    }

    /** {@code text} without any of {@code chars} at its end. */
    public static String trimEnd(String text, String chars) {
        int end = text.length();
        while (end > 0 && chars.indexOf(text.charAt(end - 1)) >= 0) {
            end--;
        }
        return text.substring(0, end);
    }

    /** {@code text} in lower case. */
    public static String lower(String text) {
        return text.toLowerCase(Locale.ROOT);
    }

    /** How many bytes {@code text} takes in UTF-8. */
    public static int bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    /** Whether {@code a} and {@code b} differ in nothing but the case of ASCII letters. */
    public static boolean equalsIgnoreAsciiCase(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        for (int i = 0; i < a.length(); i++) {
            if (asciiLower(a.charAt(i)) != asciiLower(b.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static char asciiLower(char c) {
        return c >= 'A' && c <= 'Z' ? (char) (c + ('a' - 'A')) : c;
    }

    /**
     * {@code text} quoted, with a quote, a backslash and control characters escaped, as a refusal quotes
     * the value it refused.
     */
    public static String debug(String text) {
        StringBuilder out = new StringBuilder("\"");
        text.codePoints().forEach(c -> {
            switch (c) {
                case 0 -> out.append("\\0");
                case '\t' -> out.append("\\t");
                case '\r' -> out.append("\\r");
                case '\n' -> out.append("\\n");
                case '\\' -> out.append("\\\\");
                case '"' -> out.append("\\\"");
                default -> {
                    if (c < 0x20 || c == 0x7F) {
                        out.append("\\u{").append(Integer.toHexString(c)).append('}');
                    }
                    else {
                        out.appendCodePoint(c);
                    }
                }
            }
        });
        return out.append('"').toString();
    }
}
