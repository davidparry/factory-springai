# AssuranceListener

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/AssuranceListener.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/AssuranceListener.java).

## The type

Hears what assurance decided, for metrics.

Public surface:

- `AssuranceListener NONE = new AssuranceListener() { }`
- `default void judged(Judged judged)`
- `default void unjudged(String agent, String reason)`: A judge gave no assessment; `reason` is a reason code.
- `default void reviewed(SecurityReport report)`
- `default void violated(Violation violation)`

## Training

1. What is `AssuranceListener` responsible for?
2. Which methods does `AssuranceListener` expose?
3. Which project types use `AssuranceListener`?

### Answers

1. Hears what assurance decided, for metrics.
2. `judged`, `unjudged`, `reviewed`, `violated`.
3. [Assurance](Assurance.md), [AssuranceConfig](../../config/AssuranceConfig.md) and [JudgeGate](JudgeGate.md).
