# HitlHeaders

Package `com.davidparry.factory.hitl`. Source: [factory-app/src/main/java/com/davidparry/factory/hitl/HitlHeaders.java](../../../factory-app/src/main/java/com/davidparry/factory/hitl/HitlHeaders.java).

## The type

Every reply under `/api/hitl` is kept out of caches, sends no referrer, and asks search engines not to index it, whatever produced it, because a request's page is a capability. The path is the decoded, normalized one, so an encoded form still gets the headers. A path that cannot be decoded still gets them.

Package-private and protected members:

- `protected boolean shouldNotFilter(HttpServletRequest request)`
- `protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. HitlHeaders extends `OncePerRequestFilter`.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. HitlHeaders uses `FilterChain` in this file.

## Training

1. What is `HitlHeaders` responsible for?
2. Which package-private or protected methods does `HitlHeaders` declare?
3. What does the test `aHitlPathGetsTheCapabilityHeaders` cover?

### Answers

1. Every reply under `/api/hitl` is kept out of caches, sends no referrer, and asks search engines not to index it, whatever produced it, because a request's page is a capability.
2. `shouldNotFilter`, `doFilterInternal`.
3. `aHitlPathGetsTheCapabilityHeaders` in [factory-app/src/test/java/com/davidparry/factory/hitl/HitlHeadersTest.java](../../../factory-app/src/test/java/com/davidparry/factory/hitl/HitlHeadersTest.java) is the first test of `HitlHeaders`. It exercises the behavior named by that method: a hitl path gets the capability headers. Other tests in that file: `anotherPathIsLeftAlone`, `anEncodedOrPathParameterFormStillGetsTheHeaders`.
