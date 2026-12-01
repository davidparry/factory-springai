# SecretSource

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/SecretSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/SecretSource.java).

## The type

Resolves a named secret to its value. With the secrets backend `local`, the default, it reads the process environment; any other backend reads the secret store its module supplies. A missing or blank secret fails with an `IllegalStateException` that names it, and a blank name is refused.

Public surface:

- `String resolve(String name)`: The value of the secret called `name`.

Implemented by [EnvSecretSource](../../adapter/secrets/EnvSecretSource.md) and [StoredSecretSource](../../adapter/secrets/StoredSecretSource.md).

## Training

1. What is `SecretSource` responsible for?
2. Which methods does `SecretSource` expose?
3. Which classes implement `SecretSource`?

### Answers

1. Resolves a named secret to its value.
2. `resolve`.
3. `EnvSecretSource`, `StoredSecretSource`.
