package com.davidparry.factory.adapter.gcp;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import com.davidparry.factory.adapter.messages.MessageTopic;

/**
 * The {@link MessageTopic} for run status notices on Pub/Sub. The constructor creates the topic
 * when it is missing, and each publish sends one body as one message.
 */
public final class PubSubMessageTopic implements MessageTopic {

    private final GcpHttp http;

    private final String topic;

    public PubSubMessageTopic(GcpHttp http, String project, String name) {
        this.http = http;
        this.topic = "/v1/projects/" + project + "/topics/" + name;
        http.callOk("PUT", this.topic, "{}");
    }

    @Override
    public void publish(String body) {
        String data = Base64.getEncoder().encodeToString(body.getBytes(StandardCharsets.UTF_8));
        this.http.callOk("POST", this.topic + ":publish", "{\"messages\":[{\"data\":\"" + data + "\"}]}");
    }
}
