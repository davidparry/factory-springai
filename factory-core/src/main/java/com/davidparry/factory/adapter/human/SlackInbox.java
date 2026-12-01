package com.davidparry.factory.adapter.human;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.run.HumanNotice;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * A Slack channel's incoming webhook. The message has a text fallback, a header, the facts as
 * fields, a button with the link, and a line saying anyone in the channel can use it; link
 * unfurling is off. The Slack app keeps Interactivity off, so the button only opens the link. The
 * webhook URL is the secret, and it is never logged.
 */
final class SlackInbox implements Inbox {

    /** Slack takes about one message a second per channel. */
    static final Duration INTERVAL = Duration.ofSeconds(1);

    private static final int HEADER_LIMIT = 150;

    private final String name;

    private final URI url;

    private final Set<String> events;

    private final HttpSend http;

    SlackInbox(String name, URI url, Set<String> events, HttpSend http) {
        this.name = Objects.requireNonNull(name, "name");
        this.url = Objects.requireNonNull(url, "url");
        this.events = Set.copyOf(events);
        this.http = Objects.requireNonNull(http, "http");
    }

    @Override
    public String name() {
        return this.name;
    }

    @Override
    public String type() {
        return "slack";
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
        return this.http.post(this.url, "application/json", payload(NoticeFacts.of(notice)), Map.of());
    }

    static String payload(NoticeFacts facts) {
        JsonNodeFactory nodes = JsonNodeFactory.instance;
        ObjectNode message = nodes.objectNode();
        message.put("text", escape(facts.headline()));
        message.put("unfurl_links", false);
        message.put("unfurl_media", false);
        ArrayNode blocks = message.putArray("blocks");
        ObjectNode header = blocks.addObject().put("type", "header");
        header.putObject("text").put("type", "plain_text").put("text", cut(facts.headline(), HEADER_LIMIT))
                .put("emoji", false);
        ObjectNode section = blocks.addObject().put("type", "section");
        ArrayNode fields = section.putArray("fields");
        facts.facts().forEach(fact -> fields.addObject().put("type", "mrkdwn")
                .put("text", "*" + fact.label() + "*\n" + escape(fact.value())));
        if (!facts.link().isEmpty()) {
            ObjectNode button = blocks.addObject().put("type", "actions").putArray("elements").addObject();
            button.put("type", "button").put("action_id", "open-request").put("url", facts.link())
                    .put("style", "primary");
            button.putObject("text").put("type", "plain_text").put("text", NoticeFacts.BUTTON);
        }
        blocks.addObject().put("type", "context").putArray("elements").addObject().put("type", "mrkdwn")
                .put("text", escape(facts.footer()));
        return JsonSchemas.JSON.writeValueAsString(message);
    }

    /** Slack's three control characters in {@code mrkdwn}, so a value cannot add a link or mention. */
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String cut(String text, int limit) {
        return text.length() <= limit ? text : text.substring(0, limit - 1) + "…";
    }
}
