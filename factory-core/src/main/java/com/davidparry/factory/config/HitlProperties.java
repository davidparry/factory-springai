package com.davidparry.factory.config;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.adapter.human.InboxSettings;

/**
 * {@code factory.hitl}: where the page a person answers a request on is hosted, and how each inbox
 * a pack's {@code human} block names is reached in this environment. A pack's {@code agent.md} says
 * who hears about a request; this says how.
 *
 * @param linkBase the page's address; a link is this, {@code #}, and the request's GUID
 * @param defaultInboxes the inboxes a rule tells when neither it nor its pack names any
 * @param inboxes each inbox by name
 * @param sweepEvery how often requests nobody answered before they expired are expired, and their runs resumed
 */
@ConfigurationProperties("factory.hitl")
public record HitlProperties(String linkBase, List<String> defaultInboxes, Map<String, InboxSettings> inboxes,
        Duration sweepEvery) {

    static final String LINK_BASE = "http://localhost:5174/r";

    static final Duration SWEEP_EVERY = Duration.ofMinutes(1);

    public HitlProperties {
        linkBase = linkBase == null || linkBase.isBlank() ? LINK_BASE : linkBase.strip();
        defaultInboxes = defaultInboxes == null ? List.of() : List.copyOf(defaultInboxes);
        inboxes = inboxes == null ? Map.of() : Map.copyOf(inboxes);
        sweepEvery = sweepEvery == null ? SWEEP_EVERY : sweepEvery;
    }
}
