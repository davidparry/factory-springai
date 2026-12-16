package com.davidparry.factory.domain.memory;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The requirement ids a requirements text defines: each id that opens a line, after any list
 * marker, and is followed by a colon, a full stop or a bracket, such as {@code AC-1} in
 * {@code AC-1: Refunds are audited.} or {@code REQ-10} in {@code - REQ-10) Store a card}. An id
 * mentioned inside a sentence is not defined there.
 */
public final class RequirementIds {

    private static final Pattern DEFINED = Pattern.compile("(?m)^[\\t \\-*]*([A-Z][A-Z0-9]*-\\d+)\\s*[:.)]");

    private RequirementIds() {
    }

    /** Every id {@code text} defines, in the order each is first defined; empty for no text. */
    public static Set<String> defined(String text) {
        if (text == null) {
            return Set.of();
        }
        Set<String> ids = new LinkedHashSet<>();
        Matcher matcher = DEFINED.matcher(text);
        while (matcher.find()) {
            ids.add(matcher.group(1));
        }
        return Collections.unmodifiableSet(ids);
    }

    /**
     * The ids a design has to cover: the acceptance criteria {@code text} defines, each an
     * {@code AC-} id, since a requirement is covered through its criteria. A text that defines no
     * criterion has every id it defines covered instead.
     */
    public static Set<String> covered(String text) {
        Set<String> defined = defined(text);
        Set<String> criteria = new LinkedHashSet<>();
        for (String id : defined) {
            if (id.startsWith("AC-")) {
                criteria.add(id);
            }
        }
        return criteria.isEmpty() ? defined : Collections.unmodifiableSet(criteria);
    }
}
