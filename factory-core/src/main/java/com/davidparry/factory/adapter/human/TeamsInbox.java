package com.davidparry.factory.adapter.human;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import com.davidparry.factory.domain.run.HumanNotice;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * A Teams chat or channel through a Workflows webhook, the "When a Teams webhook request is
 * received" trigger, posting an Adaptive Card 1.5 with the facts and an {@code Action.OpenUrl}
 * button. With an {@code entra} block the post carries the factory's client-credentials token, for
 * a trigger set to "Specific users in my tenant", so the URL alone cannot post.
 */
final class TeamsInbox implements Inbox {

    /** Flow bot posts are limited to 25 per 5 minutes per workflow connection. */
    static final Duration INTERVAL = Duration.ofSeconds(12);

    static final String SCOPE = "https://service.flow.microsoft.com//.default";

    private static final Pattern MARKDOWN = Pattern.compile("([\\\\`*_\\[\\]()~])");

    private final String name;

    private final URI url;

    private final Set<String> events;

    private final HttpSend http;

    private final EntraTokens tokens;

    TeamsInbox(String name, URI url, Set<String> events, HttpSend http, EntraTokens tokens) {
        this.name = Objects.requireNonNull(name, "name");
        this.url = Objects.requireNonNull(url, "url");
        this.events = Set.copyOf(events);
        this.http = Objects.requireNonNull(http, "http");
        this.tokens = tokens;
    }

    @Override
    public String name() {
        return this.name;
    }

    @Override
    public String type() {
        return "teams";
    }

    @Override
    public boolean hears(String event) {
        return this.events.contains(event);
    }

    @Override
    public Duration interval() {
        return INTERVAL;
    }

    @Override
    public Attempt send(HumanNotice notice, String delivery) {
        Map<String, String> headers = Map.of();
        if (this.tokens != null) {
            Optional<String> token = this.tokens.token(SCOPE);
            if (token.isEmpty()) {
                return new Attempt.Retry("entra-token", null);
            }
            headers = Map.of("Authorization", "Bearer " + token.get());
        }
        return this.http.post(this.url, "application/json", payload(NoticeFacts.of(notice)), headers);
    }

    static String payload(NoticeFacts facts) {
        JsonNodeFactory nodes = JsonNodeFactory.instance;
        ObjectNode card = nodes.objectNode();
        card.put("$schema", "http://adaptivecards.io/schemas/adaptive-card.json");
        card.put("type", "AdaptiveCard");
        card.put("version", "1.5");
        ArrayNode body = card.putArray("body");
        body.addObject().put("type", "TextBlock").put("text", escape(facts.headline())).put("weight", "Bolder")
                .put("size", "Medium").put("wrap", true);
        ArrayNode list = body.addObject().put("type", "FactSet").putArray("facts");
        facts.facts().forEach(fact -> list.addObject().put("title", fact.label()).put("value", escape(fact.value())));
        body.addObject().put("type", "TextBlock").put("text", escape(facts.footer())).put("isSubtle", true)
                .put("size", "Small").put("wrap", true);
        if (!facts.link().isEmpty()) {
            card.putArray("actions").addObject().put("type", "Action.OpenUrl").put("title", NoticeFacts.BUTTON)
                    .put("url", facts.link());
        }
        ObjectNode message = nodes.objectNode();
        message.put("type", "message");
        ObjectNode attachment = message.putArray("attachments").addObject();
        attachment.put("contentType", "application/vnd.microsoft.card.adaptive");
        attachment.putNull("contentUrl");
        attachment.set("content", card);
        return JsonSchemas.JSON.writeValueAsString(message);
    }

    /** The card's Markdown characters, backslash-escaped, so a value cannot add a link or emphasis. */
    static String escape(String text) {
        return MARKDOWN.matcher(text).replaceAll("\\\\$1");
    }
}
