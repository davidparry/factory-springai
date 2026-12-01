# StoredSecretSource

Package `com.davidparry.factory.adapter.secrets`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/secrets/StoredSecretSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/secrets/StoredSecretSource.java).

## The type

Resolves a named secret through the secrets backend's `SecretReader`. A missing or blank secret fails the same way a missing environment variable does.

Public surface:

- `StoredSecretSource(SecretReader reader)`
- `String resolve(String name)`

## Training

1. What is `StoredSecretSource` responsible for?
2. Which methods does `StoredSecretSource` expose?
3. What does the test `aStoredSecretResolvesToItsValue` cover?

### Answers

1. Resolves a named secret through the secrets backend's `SecretReader`.
2. `resolve`.
3. `aStoredSecretResolvesToItsValue` in [factory-core/src/test/java/com/davidparry/factory/adapter/secrets/StoredSecretSourceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/secrets/StoredSecretSourceTest.java) is the first test of `StoredSecretSource`. It exercises the behavior named by that method: a stored secret resolves to its value. Other tests in that file: `aMissingOrBlankSecretFailsTheWayAMissingVariableDoes`, `aSecretNeedsAName`.
