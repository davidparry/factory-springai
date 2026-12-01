package com.davidparry.factory.e2e;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.testcontainers.kafka.KafkaContainer;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageBatchRequestEntry;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

import io.floci.testcontainers.gcp.FlociGcpContainer;

import com.davidparry.factory.adapter.aws.AwsEndpoint;
import com.davidparry.factory.adapter.gcp.GcpHttp;
import com.davidparry.factory.adapter.messages.InMemoryRunNotice;
import com.davidparry.factory.adapter.messages.NoticeCodec;
import com.davidparry.factory.contract.ContractNames;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.StatusNotice;
import com.davidparry.factory.testsupport.JsonFixtures;

/**
 * A subscriber of its own to the status topic, as a downstream service would be: a fresh queue,
 * subscription or consumer group, so no other test or run takes its notices. What it reads it
 * deletes or acknowledges, and a notice for some other work or status waits for a later
 * {@link #await}. A local topic keeps its notices in the application's process, so its inbox reads
 * them there.
 */
abstract class NoticeInbox implements AutoCloseable {

    private static final Duration WAIT = Duration.ofSeconds(30);

    private static final NoticeCodec CODEC = new NoticeCodec(JsonFixtures.MAPPER);

    private final List<StatusNotice> unread = new ArrayList<>();

    /** What arrived since the last call, taken off the subscription. */
    abstract List<StatusNotice> receive();

    @Override
    public abstract void close();

    StatusNotice await(WorkId work, String status) {
        long deadline = System.nanoTime() + WAIT.toNanos();
        do {
            List<StatusNotice> received = receive();
            this.unread.addAll(received);
            for (Iterator<StatusNotice> notices = this.unread.iterator(); notices.hasNext();) {
                StatusNotice notice = notices.next();
                if (notice.work().equals(work) && notice.status().code().equals(status)) {
                    notices.remove();
                    return notice;
                }
            }
            if (received.isEmpty()) {
                pause();
            }
        }
        while (System.nanoTime() < deadline);
        throw new AssertionError("No %s notice for %s within %s; unread: %s".formatted(status, work.value(), WAIT,
                this.unread));
    }

    private static void pause() {
        try {
            Thread.sleep(200);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting for a notice", ex);
        }
    }

    private static List<StatusNotice> decode(List<String> bodies) {
        return bodies.stream().map(CODEC::decode).toList();
    }

    /** The local topic, which keeps every notice in the application's process; it reads those published since it opened. */
    static final class InProcess extends NoticeInbox {

        private final InMemoryRunNotice notices;

        private int read;

        InProcess(InMemoryRunNotice notices) {
            this.notices = notices;
            this.read = notices.published().size();
        }

        @Override
        List<StatusNotice> receive() {
            List<StatusNotice> published = this.notices.published();
            List<StatusNotice> arrived = published.subList(this.read, published.size());
            this.read = published.size();
            return arrived;
        }

        @Override
        public void close() {
        }
    }

    /** A queue of its own subscribed to the SNS topic, with raw delivery so each message is a notice. */
    static final class SnsToSqs extends NoticeInbox {

        private final SnsClient sns;

        private final SqsClient sqs;

        private final String queueUrl;

        private final String subscription;

        SnsToSqs(AwsEndpoint endpoint, String topic) {
            this.sns = endpoint.client(SnsClient.builder());
            this.sqs = endpoint.client(SqsClient.builder());
            String topicArn = this.sns.createTopic(request -> request.name(topic)).topicArn();
            this.queueUrl = this.sqs.createQueue(request -> request.queueName(ContractNames.unique("notices")))
                    .queueUrl();
            String queueArn = this.sqs.getQueueAttributes(request -> request.queueUrl(this.queueUrl)
                    .attributeNames(QueueAttributeName.QUEUE_ARN)).attributes().get(QueueAttributeName.QUEUE_ARN);
            this.subscription = this.sns.subscribe(request -> request.topicArn(topicArn).protocol("sqs")
                    .endpoint(queueArn)).subscriptionArn();
            this.sns.setSubscriptionAttributes(request -> request.subscriptionArn(this.subscription)
                    .attributeName("RawMessageDelivery")
                    .attributeValue("true"));
        }

        @Override
        List<StatusNotice> receive() {
            List<Message> messages = this.sqs.receiveMessage(request -> request.queueUrl(this.queueUrl)
                    .maxNumberOfMessages(10)
                    .waitTimeSeconds(1)).messages();
            if (!messages.isEmpty()) {
                this.sqs.deleteMessageBatch(request -> request.queueUrl(this.queueUrl)
                        .entries(IntStream.range(0, messages.size())
                                .mapToObj(i -> DeleteMessageBatchRequestEntry.builder()
                                        .id("m" + i)
                                        .receiptHandle(messages.get(i).receiptHandle())
                                        .build())
                                .toList()));
            }
            return decode(messages.stream().map(Message::body).toList());
        }

        @Override
        public void close() {
            this.sns.unsubscribe(request -> request.subscriptionArn(this.subscription));
            this.sqs.deleteQueue(request -> request.queueUrl(this.queueUrl));
            this.sns.close();
            this.sqs.close();
        }
    }

    /** A Pub/Sub subscription of its own on the topic; what it pulls it acknowledges. */
    static final class PubSub extends NoticeInbox {

        private final GcpHttp http;

        private final String subscription;

        PubSub(FlociGcpContainer gcp, String topic) {
            this.http = GcpHttp.emulator(gcp.getEndpoint());
            String project = "/v1/projects/" + gcp.getProjectId();
            this.subscription = project + "/subscriptions/" + ContractNames.unique("notices");
            this.http.callOk("PUT", project + "/topics/" + topic, "{}");
            this.http.callOk("PUT", this.subscription,
                    "{\"topic\":\"projects/" + gcp.getProjectId() + "/topics/" + topic + "\"}");
        }

        @Override
        @SuppressWarnings("unchecked")
        List<StatusNotice> receive() {
            GcpHttp.GcpResponse response = this.http.call("POST", this.subscription + ":pull", "{\"maxMessages\":10}");
            if (response.status() != 200) {
                throw new IllegalStateException("Pub/Sub pull returned " + response.status() + ": " + response.body());
            }
            Map<String, Object> pulled = JsonFixtures.MAPPER.readValue(response.body(), Map.class);
            List<Map<String, Object>> received = (List<Map<String, Object>>) pulled.getOrDefault("receivedMessages",
                    List.of());
            List<String> ackIds = new ArrayList<>();
            List<String> bodies = new ArrayList<>();
            for (Map<String, Object> message : received) {
                ackIds.add((String) message.get("ackId"));
                String data = (String) ((Map<String, Object>) message.get("message")).get("data");
                bodies.add(new String(Base64.getDecoder().decode(data), StandardCharsets.UTF_8));
            }
            if (!ackIds.isEmpty()) {
                this.http.callOk("POST", this.subscription + ":acknowledge",
                        JsonFixtures.MAPPER.writeValueAsString(Map.of("ackIds", ackIds)));
            }
            return decode(bodies);
        }

        @Override
        public void close() {
            this.http.call("DELETE", this.subscription, null);
        }
    }

    /** A consumer group of its own, from the start of the topic; records for other work are skipped. */
    static final class Kafka extends NoticeInbox {

        private final KafkaConsumer<String, String> consumer;

        Kafka(KafkaContainer kafka, String topic) {
            this.consumer = new KafkaConsumer<>(Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                    kafka.getBootstrapServers(), ConsumerConfig.GROUP_ID_CONFIG, ContractNames.unique("notices"),
                    ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest", ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                    StringDeserializer.class, ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                    StringDeserializer.class));
            this.consumer.subscribe(List.of(topic));
        }

        @Override
        List<StatusNotice> receive() {
            List<String> bodies = new ArrayList<>();
            for (ConsumerRecord<String, String> record : this.consumer.poll(Duration.ofMillis(500))) {
                bodies.add(record.value());
            }
            return decode(bodies);
        }

        @Override
        public void close() {
            this.consumer.close();
        }
    }
}
