package com.davidparry.factory.adapter.aws;

import software.amazon.awssdk.services.sns.SnsClient;

import com.davidparry.factory.adapter.messages.MessageTopic;

/**
 * The {@link MessageTopic} for run status notices on SNS. The constructor creates the topic by
 * name, or finds it when it is already there, and keeps its ARN; each publish sends one body as
 * the message.
 */
public final class SnsMessageTopic implements MessageTopic, AutoCloseable {

    private final SnsClient sns;

    private final String topicArn;

    public SnsMessageTopic(AwsEndpoint endpoint, String topicName) {
        this.sns = endpoint.client(SnsClient.builder());
        this.topicArn = this.sns.createTopic(request -> request.name(topicName)).topicArn();
    }

    @Override
    public void publish(String body) {
        this.sns.publish(request -> request.topicArn(this.topicArn).message(body));
    }

    /** The topic's ARN, which a subscription to it names. */
    public String topicArn() {
        return this.topicArn;
    }

    @Override
    public void close() {
        this.sns.close();
    }
}
