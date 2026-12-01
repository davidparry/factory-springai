# EnvSecretSource

Package `com.davidparry.factory.adapter.secrets`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/secrets/EnvSecretSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/secrets/EnvSecretSource.java).

## The type

Reads a secret from the process environment. A missing variable fails with its name.

Public surface:

- `String resolve(String name)`

## Training

1. What is `EnvSecretSource` responsible for?
2. Which methods does `EnvSecretSource` expose?
3. What does the test `aSetVariableResolves` cover?

### Answers

1. Reads a secret from the process environment.
2. `resolve`.
3. `aSetVariableResolves` in [factory-core/src/test/java/com/davidparry/factory/adapter/secrets/EnvSecretSourceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/secrets/EnvSecretSourceTest.java) is the first test of `EnvSecretSource`. It exercises the behavior named by that method: a set variable resolves. Other tests in that file: `aMissingVariableFailsWithItsName`, `aBlankNameIsRefused`.
