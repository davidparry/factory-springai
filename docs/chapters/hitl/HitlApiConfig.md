# HitlApiConfig

Package `com.davidparry.factory.hitl`. Source: [factory-app/src/main/java/com/davidparry/factory/hitl/HitlApiConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/hitl/HitlApiConfig.java).

## The type

The HITL API's headers, and its errors as problem details, ahead of the admin API's plain-string errors, which keep applying everywhere else.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `HitlHeaders hitlHeaders()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. HitlApiConfig uses `Bean` in this file.

## Training

1. What is `HitlApiConfig` responsible for?
2. Which beans does `HitlApiConfig` define?
3. Which tests use `HitlApiConfig`?

### Answers

1. The HITL API's headers, and its errors as problem details, ahead of the admin API's plain-string errors, which keep applying everywhere else.
2. `hitlHeaders`.
3. [HitlControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/hitl/HitlControllerTest.java).
