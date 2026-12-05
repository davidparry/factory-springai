# PrometheusClient

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/PrometheusClient.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/PrometheusClient.java).

## The type

Reads every series and alert a Prometheus server has stored. `factory.prometheus.url` names the server. When it is blank, the Prometheus tab says none is configured. The query is fixed: the tab cannot send its own PromQL.

Public surface:

- `PrometheusClient(String url, HttpClient http, Clock clock, JsonMapper json)`
- `PrometheusView read(String window)`: Every stored series and alert over `5m`, `15m`, `1h` or `6h`.

Nested record `PrometheusClient.PrometheusView`: Whether Prometheus answered, and the series and alerts it returned.

- `PrometheusView(boolean available, String message, String window, List<AlertView> alerts, List<SeriesView> series)`

Nested record `PrometheusClient.AlertView`: One alert Prometheus is firing or holding pending.

- `AlertView(String name, String state, String severity, String summary, String activeAt, String value, Map<String, String> labels)`

Nested record `PrometheusClient.SeriesView`: One stored series.

- `SeriesView(String name, Map<String, String> labels, List<PointView> points)`

Nested record `PrometheusClient.PointView`: One sample.

- `PointView(long time, double value)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. The `PrometheusClient` constructor takes `HttpClient`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `PrometheusClient` constructor takes `JsonMapper`.

## Training

1. What is `PrometheusClient` responsible for?
2. Which methods does `PrometheusClient` expose?
3. What does the test `everySeriesAndAlertIsRead` cover?

### Answers

1. Reads every series and alert a Prometheus server has stored.
2. `read`.
3. `everySeriesAndAlertIsRead` in [factory-app/src/test/java/com/davidparry/factory/admin/PrometheusClientTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/PrometheusClientTest.java) is the first test of `PrometheusClient`. It exercises the behavior named by that method: every series and alert is read. Other tests in that file: `seriesWithoutANameOrAUsablePointAreLeftOutAndAnAlertNeedsNoLabels`, `aFailedQueryIsNamedByItsStatusWhenPrometheusGivesNoErrorAndALongErrorIsCut`, `anInterruptedReadKeepsTheInterruptAndAFailureWithoutAMessageIsNamedByItsKind`, `aBlankUrlDoesNotCallPrometheus`, `aRefusedConnectionAndAPrometheusErrorStayUnavailable`, `aWindowItDoesNotOfferIsRejectedAndSoIsAUrlThatIsNotHttp`.
