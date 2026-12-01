package com.davidparry.factory.adapter.human;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.davidparry.factory.domain.run.HumanNotice;

/**
 * The fixed facts every inbox sends, in one order: what is needed, the agent, step and work, the
 * rule that fired, and the expiry, or what was decided. Each inbox escapes them for its own format.
 */
record NoticeFacts(String headline, List<Fact> facts, String link, String footer) {

    static final String BUTTON = "Open request";

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC);

    static NoticeFacts of(HumanNotice notice) {
        List<Fact> facts = new ArrayList<>();
        boolean decided = "decided".equals(notice.event());
        if (decided) {
            facts.add(new Fact("Decision", notice.outcome()));
        }
        facts.add(new Fact("Needed", "review".equals(notice.kind()) ? "A review" : "A decision"));
        facts.add(new Fact("Agent", notice.agent()));
        facts.add(new Fact("Step", notice.step()));
        facts.add(new Fact("Work", notice.work().value()));
        facts.add(new Fact("Rule", notice.rule()));
        if (!decided) {
            facts.add(new Fact("Expires", expiry(notice.expiresAtMillis())));
        }
        String headline = decided ? "Decided: " + notice.outcome() + " (" + notice.title() + ")" : notice.title();
        String footer = decided ? "The run goes on from this decision."
                : "Anyone who gets this message can use the link once before it expires.";
        return new NoticeFacts(headline, List.copyOf(facts), notice.link(), footer);
    }

    static String expiry(long millis) {
        return WHEN.format(Instant.ofEpochMilli(millis));
    }

    /** One fact, as a label and its value. */
    record Fact(String label, String value) {
    }
}
