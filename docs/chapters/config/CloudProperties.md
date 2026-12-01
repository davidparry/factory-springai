# CloudProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/CloudProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/CloudProperties.java).

## The type

The queue, topic and bucket names the run's messages and archive use on any backend other than `local`: every messages module reads `factory.messages.queue` and `factory.messages.topic`, and `CloudConfig` archives into `factory.archive.bucket`. Which backend serves each is chosen by `BackendSelection`, not here. `factory.secrets.name` binds here too, but no production code reads it.

Annotations: `@ConfigurationProperties("factory")`.

Public surface:

- `Messages getMessages()`
- `Archive getArchive()`
- `Secrets getSecrets()`

Nested class `CloudProperties.Messages`:

- `String getQueue()`
- `void setQueue(String queue)`
- `String getTopic()`
- `void setTopic(String topic)`

Nested class `CloudProperties.Archive`:

- `String getBucket()`
- `void setBucket(String bucket)`

Nested class `CloudProperties.Secrets`:

- `String getName()`
- `void setName(String name)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CloudProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `CloudProperties` responsible for?
2. Which methods does `CloudProperties` expose?
3. What does the test `everyBackendSharesTheSameNamesUnlessConfigured` cover?

### Answers

1. The queue, topic and bucket names the run's messages and archive use on any backend other than `local`: every messages module reads `factory.messages.queue` and `factory.messages.topic`, and `CloudConfig` archives into `factory.archive.bucket`.
2. `getMessages`, `getArchive`, `getSecrets`.
3. `everyBackendSharesTheSameNamesUnlessConfigured` in [factory-core/src/test/java/com/davidparry/factory/config/CloudPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/CloudPropertiesTest.java): The defaults: `factory-runs` for the queue and the bucket, `factory-run-status` for the topic, and `factory-model-key` for the secret name, which no production code reads. Other tests in that file: `theNamesBindUnderFactory`.
