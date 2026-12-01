# AdminTokenFilter

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/AdminTokenFilter.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/AdminTokenFilter.java).

## The type

Requires `factory.admin.token` as a bearer token on `/api/admin`. An empty token, which the local profile ships, leaves the API open. The token is compared without early return so its length is not revealed.

Public surface:

- `AdminTokenFilter(Environment environment)`
- `static boolean local(Environment environment)`: The local profile is in effect when it is active, or when no profile was chosen.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. AdminTokenFilter uses `FilterChain` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AdminTokenFilter extends `OncePerRequestFilter`.

## Training

1. What is `AdminTokenFilter` responsible for?
2. Which methods does `AdminTokenFilter` expose?
3. Which project types use `AdminTokenFilter`?

### Answers

1. Requires `factory.admin.token` as a bearer token on `/api/admin`.
2. `local`.
3. [AdminConfig](AdminConfig.md).
