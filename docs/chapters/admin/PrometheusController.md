# PrometheusController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/PrometheusController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/PrometheusController.java).

## The type

The Prometheus tab. It reads the samples and alerts `PrometheusClient` loaded from the configured server. It does not scrape this process itself.

Annotations: `@RestController`, `@RequestMapping("/api/admin/prometheus")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `PrometheusController(PrometheusClient prometheus)`
- `PrometheusClient.PrometheusView prometheus(String window)`: Every series and alert stored over the named window.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. PrometheusController uses `CrossOrigin` in this file.

## Training

1. What is `PrometheusController` responsible for?
2. Which methods does `PrometheusController` expose?
3. What does the test `anUnconfiguredServerIsExplained` cover?

### Answers

1. The Prometheus tab.
2. `prometheus`.
3. `anUnconfiguredServerIsExplained` in [factory-app/src/test/java/com/davidparry/factory/admin/PrometheusControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/PrometheusControllerTest.java) is the first test of `PrometheusController`. It exercises the behavior named by that method: an unconfigured server is explained. Other tests in that file: `aWindowItDoesNotOfferIsRejected`, `aTokenGatesIt`.
