# PrometheusReadConfig

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/PrometheusReadConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/PrometheusReadConfig.java).

## The type

The client that reads `factory.prometheus.url`. An empty URL leaves the Prometheus tab explaining that no server is configured, and does not stop startup. The class is not named PrometheusConfig: Spring Boot already registers a bean of that name for the scrape endpoint.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `PrometheusClient prometheusClient(Environment environment)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. StepFailures reads its HttpTimeoutException as a timeout. PrometheusReadConfig uses `HttpClient` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. PrometheusReadConfig uses `Bean` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. PrometheusReadConfig uses `JsonMapper` in this file.

## Training

1. What is `PrometheusReadConfig` responsible for?
2. Which beans does `PrometheusReadConfig` define?
3. What does the `prometheusClient` bean of `PrometheusReadConfig` take?

### Answers

1. The client that reads `factory.prometheus.url`.
2. `prometheusClient`.
3. `prometheusClient` takes `environment` (`Environment`), which Spring injects. Source: [factory-app/src/main/java/com/davidparry/factory/admin/PrometheusReadConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/PrometheusReadConfig.java).
