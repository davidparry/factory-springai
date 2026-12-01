# OutputCheck

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/OutputCheck.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/OutputCheck.java).

## The type

Whether a step's output, as the JSON stored with its attempt, matches an `output` rule.

Annotations: `@FunctionalInterface`.

Public surface:

- `boolean matches(String output)`

Implemented by [SchemaOutputCheck](../../adapter/human/SchemaOutputCheck.md).

## Training

1. What is `OutputCheck` responsible for?
2. Which methods does `OutputCheck` expose?
3. Which classes implement `OutputCheck`?

### Answers

1. Whether a step's output, as the JSON stored with its attempt, matches an `output` rule.
2. `matches`.
3. `SchemaOutputCheck`.
