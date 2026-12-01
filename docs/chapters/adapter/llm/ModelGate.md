# ModelGate

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelGate.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelGate.java).

## The type

Asked by `ModelRouter` before every call whether the model about to take it may be used.

Annotations: `@FunctionalInterface`.

Public surface:

- `void requireUsable(ResolvedModel model)`: Throws `ModelLimitsException` when the model is disabled.
- `static ModelGate open()`: A gate that lets every model through.

Implemented by [ModelLimitsVerifier](ModelLimitsVerifier.md).

## Training

1. What is `ModelGate` responsible for?
2. Which methods does `ModelGate` expose?
3. Which classes implement `ModelGate`?

### Answers

1. Asked by `ModelRouter` before every call whether the model about to take it may be used.
2. `requireUsable`, `open`.
3. `ModelLimitsVerifier`.
