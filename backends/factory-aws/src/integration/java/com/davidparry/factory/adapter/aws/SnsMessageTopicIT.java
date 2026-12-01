package com.davidparry.factory.adapter.aws;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

import com.davidparry.factory.adapter.messages.MessageTopic;
import com.davidparry.factory.contract.MessageTopicContract;

/** Reads the topic the way a notice consumer would: an SQS queue subscribed with raw delivery. */
class SnsMessageTopicIT extends MessageTopicContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected MessageTopic newTopic(String name) {
        return this.opened.add(new SnsMessageTopic(FlociAws.endpoint(), name));
    }

    @Override
    protected Subscription subscribe(MessageTopic topic, String name) {
        SqsClient sqs = this.opened.add(FlociAws.endpoint().client(SqsClient.builder()));
        String queueUrl = sqs.createQueue(request -> request.queueName(name + "-reader")).queueUrl();
        String queueArn = sqs.getQueueAttributes(request -> request.queueUrl(queueUrl)
                .attributeNames(QueueAttributeName.QUEUE_ARN)).attributes().get(QueueAttributeName.QUEUE_ARN);
        try (SnsClient sns = FlociAws.endpoint().client(SnsClient.builder())) {
            String subscription = sns.subscribe(request -> request.topicArn(((SnsMessageTopic) topic).topicArn())
                    .protocol("sqs").endpoint(queueArn)).subscriptionArn();
            sns.setSubscriptionAttributes(request -> request.subscriptionArn(subscription)
                    .attributeName("RawMessageDelivery").attributeValue("true"));
        }
        return max -> {
            List<Message> messages = sqs.receiveMessage(request -> request.queueUrl(queueUrl).waitTimeSeconds(1)
                    .maxNumberOfMessages(Math.min(max, 10))).messages();
            messages.forEach(message -> sqs.deleteMessage(request -> request.queueUrl(queueUrl)
                    .receiptHandle(message.receiptHandle())));
            return messages.stream().map(Message::body).toList();
        };
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
