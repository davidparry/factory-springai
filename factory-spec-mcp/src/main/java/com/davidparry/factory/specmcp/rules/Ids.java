package com.davidparry.factory.specmcp.rules;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.regex.Pattern;

import com.davidparry.factory.specmcp.catalog.Requirement;
import com.davidparry.factory.specmcp.catalog.SpecCatalog;
import com.davidparry.factory.specmcp.catalog.SpecFile;

/**
 * The shape of a requirement id and where the next one comes from. Every id carries a prefix, a dash and
 * a number: {@code REQ-003}, {@code CLI-009}. Nothing configures the prefix; it is read off the catalog
 * the id is drafted into, so a spec keeps the convention it already has. Asks are numbered under
 * {@code ASK} whatever the actionable requirements carry.
 */
public final class Ids {

    /** The prefix asks are numbered under. */
    public static final String ASK_PREFIX = "ASK";

    /** The prefix used when a catalog holds nothing to read one from. */
    public static final String DEFAULT_PREFIX = "REQ";

    /** The narrowest number the padding produces, so a fresh catalog starts at {@code REQ-001}. */
    static final int MIN_WIDTH = 3;

    private static final Pattern ID = Pattern.compile("[A-Z][A-Z0-9]*-\\p{Nd}+");

    private Ids() {
    }

    /** Whether {@code text} reads as an id. Case-sensitive: a lowercase id is malformed. */
    public static boolean isIdShape(String text) {
        return ID.matcher(text).matches();
    }

    /** {@code id} as its prefix and its digits, when it reads as an id. */
    public static Optional<String[]> split(String id) {
        if (!isIdShape(id)) {
            return Optional.empty();
        }
        int cut = id.lastIndexOf('-');
        return Optional.of(new String[] { id.substring(0, cut), id.substring(cut + 1) });
    }

    /**
     * The prefix new requirements in {@code targetFile} carry: the first one among the file's own
     * requirements, then its ancestors' up the include tree, then anything in the catalog, then
     * {@link #DEFAULT_PREFIX}. Asks are not read.
     */
    public static String prefixFor(SpecCatalog catalog, String targetFile) {
        Optional<String> own = catalog.file(targetFile).flatMap(Ids::firstPrefix);
        if (own.isPresent()) {
            return own.get();
        }
        Optional<String> ancestor = catalog.parentOf(targetFile);
        while (ancestor.isPresent()) {
            Optional<String> found = catalog.file(ancestor.get()).flatMap(Ids::firstPrefix);
            if (found.isPresent()) {
                return found.get();
            }
            ancestor = catalog.parentOf(ancestor.get());
        }
        return catalog.files().stream().map(Ids::firstPrefix).flatMap(Optional::stream).findFirst()
            .orElse(DEFAULT_PREFIX);
    }

    /**
     * The next free id for {@code targetFile}: its prefix, one past the highest number the whole catalog
     * already gives that prefix, at the widest width already in use.
     */
    public static String nextId(SpecCatalog catalog, String targetFile) {
        String prefix = prefixFor(catalog, targetFile);
        return next(prefix, catalog.files().stream().flatMap(file -> file.spec().requirements.stream()).toList());
    }

    /** The next free ask id among {@code requirements}. */
    public static String nextAskId(List<Requirement> requirements) {
        return next(ASK_PREFIX, requirements);
    }

    private static String next(String prefix, List<Requirement> requirements) {
        long max = 0;
        int width = MIN_WIDTH;
        for (Requirement requirement : requirements) {
            Optional<String[]> parts = split(requirement.id).filter(p -> p[0].equals(prefix));
            OptionalLong number = parts.map(p -> parseU32(p[1])).orElse(OptionalLong.empty());
            if (number.isPresent()) {
                max = Math.max(max, number.getAsLong());
                width = Math.max(width, parts.get()[1].length());
            }
        }
        String digits = Long.toString(max + 1);
        return prefix + "-" + "0".repeat(Math.max(0, width - digits.length())) + digits;
    }

    private static Optional<String> firstPrefix(SpecFile file) {
        return file.spec().requirements.stream().filter(r -> !r.isAsk()).map(r -> split(r.id))
            .flatMap(Optional::stream).map(parts -> parts[0]).findFirst();
    }

    /** {@code digits} as an unsigned 32-bit number, when they are ASCII digits that fit one. */
    static OptionalLong parseU32(String digits) {
        if (!digits.chars().allMatch(c -> c >= '0' && c <= '9')) {
            return OptionalLong.empty();
        }
        String significant = digits.replaceFirst("^0+(?=.)", "");
        if (significant.length() > 10) {
            return OptionalLong.empty();
        }
        long value = Long.parseLong(significant);
        return value > 0xFFFF_FFFFL ? OptionalLong.empty() : OptionalLong.of(value);
    }
}
