package com.davidparry.factory.adapter.kafka;

import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.json.JsonMapper;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;

import com.davidparry.factory.adapter.events.BoardEventCodec;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.config.CloudProperties;
import com.davidparry.factory.config.MemoryProperties;

/**
 * Kafka for run intake and notices when messages use {@code kafka}, and for board events when
 * {@code factory.memory.events.backends} lists it. The clients start from Boot's Kafka factories, so
 * {@code spring.kafka.*} and service connections apply; Boot's admin creates any missing topic at
 * startup with the broker's default partitions and replication.
 */
@AutoConfiguration(after = KafkaAutoConfiguration.class)
@ConditionalOnBackend("kafka")
@EnableConfigurationProperties(KafkaBackendProperties.class)
public class KafkaMessagingAutoConfiguration {

    @Bean
    KafkaSender kafkaSender(DefaultKafkaProducerFactory<?, ?> kafkaProducerFactory, KafkaBackendProperties kafka) {
        return KafkaSender.from(kafkaProducerFactory, kafka.getSendTimeout());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")
    NewTopic kafkaRunsTopic(CloudProperties names) {
        return TopicBuilder.name(names.getMessages().getQueue()).build();
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")
    NewTopic kafkaRunStatusTopic(CloudProperties names) {
        return TopicBuilder.name(names.getMessages().getTopic()).build();
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EVENTS, value = "kafka")
    NewTopic kafkaBoardEventsTopic(KafkaBackendProperties kafka) {
        return TopicBuilder.name(kafka.getEventsTopic()).build();
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")
    KafkaMessageQueue kafkaIntakeQueue(KafkaSender sender, DefaultKafkaConsumerFactory<?, ?> kafkaConsumerFactory,
            CloudProperties names, KafkaBackendProperties kafka) {
        return new KafkaMessageQueue(sender, kafkaConsumerFactory, names.getMessages().getQueue(), kafka.getGroup(),
                kafka.getPollTimeout());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")
    KafkaMessageTopic kafkaStatusTopic(KafkaSender sender, CloudProperties names) {
        return new KafkaMessageTopic(sender, names.getMessages().getTopic());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EVENTS, value = "kafka")
    KafkaBoardEvents kafkaBoardEvents(KafkaSender sender, KafkaBackendProperties kafka, BoardEventCodec codec,
            MemoryProperties memory, MeterRegistry registry, JsonMapper json) {
        return new KafkaBoardEvents(sender, kafka.getEventsTopic(), codec, memory.includeEventPayload(), registry,
                json);
    }
}
