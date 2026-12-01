package com.davidparry.factory.adapter.aws;

import java.util.ArrayList;
import java.util.List;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.QueueDoesNotExistException;

import com.davidparry.factory.adapter.messages.MessageQueue;

/**
 * The {@link MessageQueue} for run intake on SQS. The constructor looks the queue up by name and
 * creates it when it is missing. A receive takes at most 10 messages, waiting up to a second for
 * the first, and deletes each one before it returns their bodies.
 */
public final class SqsMessageQueue implements MessageQueue, AutoCloseable {

    private final SqsClient sqs;

    private final String queueUrl;

    public SqsMessageQueue(AwsEndpoint endpoint, String queueName) {
        this.sqs = endpoint.client(SqsClient.builder());
        this.queueUrl = ensure(this.sqs, queueName);
    }

    @Override
    public void send(String body) {
        this.sqs.sendMessage(request -> request.queueUrl(this.queueUrl).messageBody(body));
    }

    @Override
    public List<String> receive(int max) {
        List<Message> messages = this.sqs
                .receiveMessage(request -> request.queueUrl(this.queueUrl).maxNumberOfMessages(Math.min(max, 10))
                        .waitTimeSeconds(1))
                .messages();
        List<String> bodies = new ArrayList<>();
        for (Message message : messages) {
            bodies.add(message.body());
            this.sqs.deleteMessage(request -> request.queueUrl(this.queueUrl).receiptHandle(message.receiptHandle()));
        }
        return List.copyOf(bodies);
    }

    @Override
    public void close() {
        this.sqs.close();
    }

    private static String ensure(SqsClient sqs, String queueName) {
        try {
            return sqs.getQueueUrl(request -> request.queueName(queueName)).queueUrl();
        }
        catch (QueueDoesNotExistException missing) {
            return sqs.createQueue(request -> request.queueName(queueName)).queueUrl();
        }
    }
}
