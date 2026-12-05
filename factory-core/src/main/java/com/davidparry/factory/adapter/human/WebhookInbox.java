package com.davidparry.factory.adapter.human;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.davidparry.factory.domain.run.HumanNotice;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Any bus, relay or notification service that takes a webhook: a CloudEvents 1.0 JSON event,
 * {@code com.davidparry.factory.human.request.opened} or {@code .decided}, signed per Standard
 * Webhooks with {@code webhook-id}, the same on every attempt, {@code webhook-timestamp} and
 * {@code webhook-signature}. A signing secret written {@code whsec_<base64>} is decoded; any other
 * is used as its UTF-8 bytes.
 */
final class WebhookInbox implements Inbox {

    static final String EVENT = "com.davidparry.factory.human.request.";

    static final String SOURCE = "/factory/human-requests";

    private final String name;

    private final URI url;

    private final byte[] key;

    private final Set<String> events;

    private final HttpSend http;

    private final Clock clock;

    WebhookInbox(String name, URI url, String secret, Set<String> events, HttpSend http, Clock clock) {
        this.name = Objects.requireNonNull(name, "name");
        this.url = Objects.requireNonNull(url, "url");
        this.key = key(Objects.requireNonNull(secret, "secret"));
        this.events = Set.copyOf(events);
        this.http = Objects.requireNonNull(http, "http");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String name() {
        return this.name;
    }

    @Override
    public String type() {
        return "webhook";
    }

    @Override
    public boolean hears(String event) {
        return this.events.contains(event);
    }

    @Override
    public Attempt send(HumanNotice notice, String delivery) {
        Instant now = this.clock.instant();
        String id = "msg_" + delivery;
        String body = event(notice, id, now);
        String timestamp = Long.toString(now.getEpochSecond());
        return this.http.post(this.url, "application/cloudevents+json", body, Map.of("webhook-id", id,
                "webhook-timestamp", timestamp, "webhook-signature", "v1," + sign(this.key, id, timestamp, body)));
    }

    static String event(HumanNotice notice, String id, Instant now) {
        ObjectNode event = JsonNodeFactory.instance.objectNode();
        event.put("specversion", "1.0");
        event.put("type", EVENT + notice.event());
        event.put("source", SOURCE);
        event.put("id", id);
        event.put("time", now.toString());
        event.put("subject", notice.request());
        event.put("datacontenttype", "application/json");
        ObjectNode data = event.putObject("data");
        data.put("work", notice.work().value());
        data.put("request", notice.request());
        data.put("kind", notice.kind());
        data.put("agent", notice.agent());
        data.put("step", notice.step());
        data.put("rule", notice.rule());
        data.put("title", notice.title());
        data.put("expiresAt", Instant.ofEpochMilli(notice.expiresAtMillis()).toString());
        if (!notice.link().isEmpty()) {
            data.put("link", notice.link());
        }
        if (!notice.outcome().isEmpty()) {
            data.put("outcome", notice.outcome());
        }
        return JsonSchemas.JSON.writeValueAsString(event);
    }

    /** Standard Webhooks: base64 of HMAC-SHA256 over {@code id.timestamp.body}. */
    static String sign(byte[] key, String id, String timestamp, String body) {
        return sign("HmacSHA256", key, id, timestamp, body);
    }

    static String sign(String algorithm, byte[] key, String id, String timestamp, String body) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(key, algorithm));
            return Base64.getEncoder().encodeToString(mac.doFinal((id + "." + timestamp + "." + body)
                    .getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("This JVM cannot sign with " + algorithm, ex);
        }
    }

    static byte[] key(String secret) {
        if (secret.startsWith("whsec_")) {
            return Base64.getDecoder().decode(secret.substring("whsec_".length()));
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }
}
