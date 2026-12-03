package com.davidparry.factory.adapter.kafka;

import java.util.ArrayList;
import java.util.List;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.events.BoardEventCodec;
import com.davidparry.factory.adapter.events.BoardEventPublisher;
import com.davidparry.factory.adapter.messages.IntakeCodec;
import com.davidparry.factory.adapter.messages.MessageQueue;
import com.davidparry.factory.adapter.messages.MessageTopic;
import com.davidparry.factory.adapter.messages.QueueRunIntake;
import com.davidparry.factory.config.CloudProperties;
import com.davidparry.factory.config.MemoryProperties;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RunIntake;
import com.davidparry.factory.testsupport.JsonFixtures;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link KafkaMessagingAutoConfiguration} on a broker, after Boot's Kafka auto-configuration: messages
 * on {@code kafka} get the intake queue and notice topic, board events on {@code kafka} get the
 * publisher, and every topic they use exists once the context has started.
 */
class KafkaMessagingAutoConfigurationIT {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(CoreBeans.class)
            .withConfiguration(AutoConfigurations.of(KafkaAutoConfiguration.class, KafkaMessagingAutoConfiguration.class))
            .withPropertyValues("spring.kafka.bootstrap-servers=" + KafkaBroker.bootstrapServers());

    @Test
    void messagesOnKafkaRoundTripAnIntakeMessage() {
        String queue = unique("runs");
        String topic = unique("run-status");
        this.contexts.withPropertyValues("factory.messages.backend=kafka", "factory.messages.queue=" + queue,
                "factory.messages.topic=" + topic, "factory.kafka.group=" + unique("group"),
                "factory.kafka.send-timeout=3s", "factory.kafka.poll-timeout=500ms")
                .run(context -> {
                    assertThat(context.getBean(MessageQueue.class)).isInstanceOf(KafkaMessageQueue.class);
                    assertThat(context.getBean(MessageTopic.class)).isInstanceOf(KafkaMessageTopic.class);
                    assertThat(context).doesNotHaveBean(BoardEventPublisher.class);
                    assertThat(KafkaBroker.topics()).contains(queue, topic);
                    assertThat(context.getBean(KafkaBackendProperties.class)).satisfies(kafka -> {
                        assertThat(kafka.getSendTimeout()).hasSeconds(3);
                        assertThat(kafka.getPollTimeout()).hasMillis(500);
                    });

                    WorkId work = new WorkId("kafka-config");
                    RunIntake intake = new QueueRunIntake(context.getBean(MessageQueue.class),
                            new IntakeCodec(JsonFixtures.MAPPER));
                    intake.send(new IntakeMessage(work, IntakeMessage.Kind.START, "Must charge in EUR.", List.of()));
                    assertThat(poll(intake)).singleElement().extracting(IntakeMessage::work).isEqualTo(work);
                });
    }

    @Test
    void boardEventsOnKafkaGetAPublisherAndTheirTopic() {
        String events = unique("board-events");
        this.contexts.withPropertyValues("factory.memory.events.backends=kafka", "factory.kafka.events-topic=" + events)
                .run(context -> {
                    assertThat(context.getBean(BoardEventPublisher.class)).isInstanceOf(KafkaBoardEvents.class);
                    assertThat(context).doesNotHaveBean(MessageQueue.class).doesNotHaveBean(MessageTopic.class);
                    assertThat(KafkaBroker.topics()).contains(events);
                });
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.withPropertyValues("factory.cloud=local").run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(KafkaBackendProperties.class)
                .doesNotHaveBean(KafkaSender.class)
                .doesNotHaveBean(MessageQueue.class)
                .doesNotHaveBean(BoardEventPublisher.class));
    }

    private static List<IntakeMessage> poll(RunIntake intake) {
        List<IntakeMessage> received = new ArrayList<>();
        long deadline = System.nanoTime() + 20_000_000_000L;
        while (received.isEmpty() && System.nanoTime() < deadline) {
            received.addAll(intake.poll(1));
        }
        return received;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties({ CloudProperties.class, MemoryProperties.class })
    static class CoreBeans {

        @Bean
        BoardEventCodec boardEventCodec() {
            return new BoardEventCodec(JsonFixtures.MAPPER);
        }

        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }

        @Bean
        JsonMapper jsonMapper() {
            return JsonFixtures.MAPPER;
        }
    }
}
