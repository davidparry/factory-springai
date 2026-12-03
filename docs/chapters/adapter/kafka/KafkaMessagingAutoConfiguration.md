# KafkaMessagingAutoConfiguration

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessagingAutoConfiguration.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessagingAutoConfiguration.java).

## The type

Kafka for run intake and notices when messages use `kafka`, and for board events when `factory.memory.events.backends` lists it. The clients start from Boot's Kafka factories, so `spring.kafka.*` and service connections apply; Boot's admin creates any missing topic at startup with the broker's default partitions and replication.

Annotations: `@AutoConfiguration(after = KafkaAutoConfiguration.class)`, `@ConditionalOnBackend("kafka")`, `@EnableConfigurationProperties(KafkaBackendProperties.class)`.

Beans:

- `KafkaSender kafkaSender(DefaultKafkaProducerFactory<?, ?> kafkaProducerFactory, KafkaBackendProperties kafka)`
- `NewTopic kafkaRunsTopic(CloudProperties names)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")`
- `NewTopic kafkaRunStatusTopic(CloudProperties names)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")`
- `NewTopic kafkaBoardEventsTopic(KafkaBackendProperties kafka)` when `@ConditionalOnBackend(component = BackendComponent.EVENTS, value = "kafka")`
- `KafkaMessageQueue kafkaIntakeQueue(KafkaSender sender, DefaultKafkaConsumerFactory<?, ?> kafkaConsumerFactory, CloudProperties names, KafkaBackendProperties kafka)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")`
- `KafkaMessageTopic kafkaStatusTopic(KafkaSender sender, CloudProperties names)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "kafka")`
- `KafkaBoardEvents kafkaBoardEvents(KafkaSender sender, KafkaBackendProperties kafka, BoardEventCodec codec, MemoryProperties memory, MeterRegistry registry, JsonMapper json)` when `@ConditionalOnBackend(component = BackendComponent.EVENTS, value = "kafka")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-kafka/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. KafkaMessagingAutoConfiguration uses `MeterRegistry` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. KafkaMessagingAutoConfiguration uses `JsonMapper` in this file.
- **Apache Kafka client.** Consumer, ConsumerRecord, TopicPartition, OffsetAndMetadata, ProducerConfig, and NewTopic. One consumer per queue, used by one thread at a time, with offsets committed by hand. Board events are keyed by work, so one work's events keep the order they were sent in. KafkaMessagingAutoConfiguration uses `NewTopic` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. KafkaMessagingAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. KafkaMessagingAutoConfiguration uses `Bean` in this file.
- **Spring for Apache Kafka.** KafkaTemplate, ProducerFactory, ConsumerFactory, and TopicBuilder, over the Apache Kafka client. Run intake, run notices and board events are records on topics. A send waits a bounded time, and intake offsets are committed before the messages are returned. KafkaMessagingAutoConfiguration uses `TopicBuilder` in this file.

## Training

1. What is `KafkaMessagingAutoConfiguration` responsible for?
2. Which beans does `KafkaMessagingAutoConfiguration` define?
3. What does the test `messagesOnKafkaRoundTripAnIntakeMessage` cover?

### Answers

1. Kafka for run intake and notices when messages use `kafka`, and for board events when `factory.memory.events.backends` lists it.
2. `kafkaSender`, `kafkaRunsTopic`, `kafkaRunStatusTopic`, `kafkaBoardEventsTopic`, `kafkaIntakeQueue`, `kafkaStatusTopic`, `kafkaBoardEvents`.
3. `messagesOnKafkaRoundTripAnIntakeMessage` in [backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessagingAutoConfigurationIT.java](../../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessagingAutoConfigurationIT.java) is the first test of `KafkaMessagingAutoConfiguration`. It exercises the behavior named by that method: messages on kafka round trip an intake message. Other tests in that file: `boardEventsOnKafkaGetAPublisherAndTheirTopic`, `otherBackendsLeaveTheModuleOut`.
