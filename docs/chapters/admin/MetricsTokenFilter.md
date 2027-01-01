# MetricsTokenFilter

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/MetricsTokenFilter.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/MetricsTokenFilter.java).

## The type

Requires a bearer token on `/actuator/metrics` and `/actuator/prometheus` outside the local profile. The token is `factory.metrics.token` when that is set, or an admin token. Health and info stay open. On the local profile the endpoints stay open, as they ship.

Public surface:

- `MetricsTokenFilter(Environment environment)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MetricsTokenFilter uses `FilterChain` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MetricsTokenFilter extends `OncePerRequestFilter`.

## Training

1. What is `MetricsTokenFilter` responsible for?
2. Where does `MetricsTokenFilter` live?
3. What does the test `onTheLocalProfileMetricsStayOpen` cover?

### Answers

1. Requires a bearer token on `/actuator/metrics` and `/actuator/prometheus` outside the local profile.
2. `factory-app/src/main/java/com/davidparry/factory/admin/MetricsTokenFilter.java`.
3. `onTheLocalProfileMetricsStayOpen` in [factory-app/src/test/java/com/davidparry/factory/admin/MetricsTokenFilterTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/MetricsTokenFilterTest.java) is the first test of `MetricsTokenFilter`. It exercises the behavior named by that method: on the local profile metrics stay open. Other tests in that file: `outsideLocalTheAdminTokenOrAMetricsTokenOpensTheScrape`, `aPersonsTokenAlsoOpensTheScrape`, `anEncodedMetricsPathStillRequiresTheToken`, `withNoProfileChosenTheEndpointsStayOpen`, `outsideLocalWithNoTokenEveryScrapeIsRefused`.
