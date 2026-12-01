package com.davidparry.factory.adapter.human;

import java.util.List;

/**
 * How one named inbox is reached in this environment. Every secret is named, not written: its value
 * comes from the deployment's secret source.
 *
 * @param type {@code slack}, {@code teams}, {@code email}, {@code webhook}, {@code status-topic} or
 *        {@code memory}
 * @param urlSecret the secret holding the Slack, Teams or webhook URL
 * @param signingSecret the secret a webhook's events are signed with
 * @param entra the Entra app Teams and Graph tokens come from
 * @param transport {@code smtp}, the default, or {@code graph}, for an email inbox
 * @param from the mailbox an email comes from
 * @param to the addresses an email goes to, such as a distribution list
 * @param events {@code opened}, the default, and {@code decided}
 * @param graphUrl Microsoft Graph's base URL, for a test double
 */
public record InboxSettings(String type, String urlSecret, String signingSecret, Entra entra, String transport,
        String from, List<String> to, List<String> events, String graphUrl) {

    public InboxSettings {
        to = to == null ? List.of() : List.copyOf(to);
        events = events == null ? List.of() : List.copyOf(events);
    }

    /**
     * An Entra app's client credentials.
     *
     * @param clientSecret the secret holding the app's client secret
     * @param authority the token authority's base URL, for a test double
     */
    public record Entra(String tenantId, String clientId, String clientSecret, String authority) {
    }
}
