# RoutingSettings

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoutingSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoutingSettings.java).

## The type

How long the router stays off a model that failed, and whether a model near its budget yields.

Public surface:

- `RoutingSettings(Duration cooldown, Duration unauthorizedCooldown, Duration maxRetryAfter, boolean budgetAware, Double softLimit)`
- `static RoutingSettings defaults()`

## Training

1. What is `RoutingSettings` responsible for?
2. Which methods does `RoutingSettings` expose?
3. Which project types use `RoutingSettings`?

### Answers

1. How long the router stays off a model that failed, and whether a model near its budget yields.
2. `defaults`.
3. [ModelRouter](ModelRouter.md) and [ModelsProperties](../../config/ModelsProperties.md).
