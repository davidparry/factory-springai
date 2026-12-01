package com.davidparry.factory.adapter.gcp;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.davidparry.factory.adapter.messages.MessageQueue;

/**
 * The {@link MessageQueue} for run intake on Pub/Sub: a topic and a subscription to it, both named
 * after the queue, which the constructor creates when they are missing. Sending publishes to the
 * topic; receiving pulls from the subscription and acknowledges every message it returns. Google
 * holds a pull open until a message arrives, so a pull that outlasts the request timeout reads as
 * empty.
 */
public final class PubSubMessageQueue implements MessageQueue {

    private static final Pattern MESSAGE = Pattern.compile("\"ackId\"\\s*:\\s*\"([^\"]+)\"[^\\{]*\\{[^}]*\"data\"\\s*:\\s*\"([^\"]*)\"");

    private final GcpHttp http;

    private final String topic;

    private final String subscription;

    public PubSubMessageQueue(GcpHttp http, String project, String name) {
        this.http = http;
        this.topic = "/v1/projects/" + project + "/topics/" + name;
        this.subscription = "/v1/projects/" + project + "/subscriptions/" + name;
        http.callOk("PUT", this.topic, "{}");
        http.callOk("PUT", this.subscription, "{\"topic\":\"projects/" + project + "/topics/" + name + "\"}");
    }

    @Override
    public void send(String body) {
        String data = Base64.getEncoder().encodeToString(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        this.http.callOk("POST", this.topic + ":publish", "{\"messages\":[{\"data\":\"" + data + "\"}]}");
    }

    @Override
    public List<String> receive(int max) {
        GcpHttp.GcpResponse response;
        try {
            response = this.http.call("POST", this.subscription + ":pull", "{\"maxMessages\":" + Math.max(1, max) + "}");
        }
        catch (GcpHttp.TimedOut nothingArrived) {
            return List.of();
        }
        if (response.status() == 404 || response.body().isBlank()) {
            return List.of();
        }
        if (response.status() < 200 || response.status() >= 300) {
            throw new IllegalStateException("Pub/Sub pull returned " + response.status());
        }
        List<String> bodies = new ArrayList<>();
        List<String> acks = new ArrayList<>();
        Matcher matcher = MESSAGE.matcher(response.body());
        while (matcher.find()) {
            acks.add(matcher.group(1));
            bodies.add(new String(Base64.getDecoder().decode(matcher.group(2)), java.nio.charset.StandardCharsets.UTF_8));
        }
        if (!acks.isEmpty()) {
            StringBuilder json = new StringBuilder("{\"ackIds\":[");
            for (int i = 0; i < acks.size(); i++) {
                if (i > 0) {
                    json.append(',');
                }
                json.append('"').append(acks.get(i)).append('"');
            }
            json.append("]}");
            this.http.callOk("POST", this.subscription + ":acknowledge", json.toString());
        }
        return List.copyOf(bodies);
    }
}
