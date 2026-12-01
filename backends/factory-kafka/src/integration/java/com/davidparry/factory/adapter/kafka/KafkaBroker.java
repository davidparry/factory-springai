package com.davidparry.factory.adapter.kafka;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.errors.TopicExistsException;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.testcontainers.kafka.KafkaContainer;

import com.davidparry.factory.testsupport.TestImages;

/**
 * One broker for every Kafka test, started on first use. Each test names its own topics and
 * consumer groups, so they share it without seeing each other's records.
 */
final class KafkaBroker {

    /** More than one partition, so commits and ordering are checked per partition. */
    static final int PARTITIONS = 3;

    /** Each test joins a new consumer group; without the 3s wait for more members, joins are quick. */
    private static final KafkaContainer KAFKA = new KafkaContainer(TestImages.KAFKA)
        .withEnv("KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS", "0")
        .withStartupAttempts(2);

    static {
        KAFKA.start();
    }

    private KafkaBroker() {
    }

    static String bootstrapServers() {
        return KAFKA.getBootstrapServers();
    }

    static KafkaSender sender() {
        return KafkaSender.from(new DefaultKafkaProducerFactory<>(
                Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers())), Duration.ofSeconds(5));
    }

    static DefaultKafkaConsumerFactory<?, ?> consumers() {
        return new DefaultKafkaConsumerFactory<>(Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers()));
    }

    static void createTopic(String name) {
        try (Admin admin = Admin.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers()))) {
            admin.createTopics(List.of(new NewTopic(name, PARTITIONS, (short) 1))).all().get();
        }
        catch (ExecutionException ex) {
            if (!(ex.getCause() instanceof TopicExistsException)) {
                throw new IllegalStateException("Could not create topic " + name, ex);
            }
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted creating topic " + name, ex);
        }
    }

    static List<String> topics() {
        try (Admin admin = Admin.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers()))) {
            return new ArrayList<>(admin.listTopics().names().get());
        }
        catch (ExecutionException ex) {
            throw new IllegalStateException("Could not list topics", ex);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted listing topics", ex);
        }
    }

    /** The clients one test opened, closed after it, newest first. */
    static final class Opened {

        private final List<AutoCloseable> clients = new ArrayList<>();

        <T extends AutoCloseable> T add(T client) {
            this.clients.add(client);
            return client;
        }

        void closeAll() throws Exception {
            for (int i = this.clients.size() - 1; i >= 0; i--) {
                this.clients.get(i).close();
            }
            this.clients.clear();
        }
    }
}
