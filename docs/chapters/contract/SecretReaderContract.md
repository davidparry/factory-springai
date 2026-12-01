# SecretReaderContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/SecretReaderContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/SecretReaderContract.java).

## The type

What every `SecretReader` adapter must do: read a stored secret back character for character, and a missing one as `null`. Each adapter's test extends this class, supplies a reader through `newReader` and stores the secrets it reads through `store`.

Package-private and protected members:

- `protected abstract SecretReader newReader()`: A reader of the backend `store` writes to.
- `protected abstract void store(String name, String value)`: Stores a secret the way an operator would, outside the application.

Tests every implementation runs:

- `aStoredSecretIsReadExactly`: A stored secret is read exactly.
- `aMissingSecretReadsAsNull`: A missing secret reads as null.

Run by [InMemorySecretReaderTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySecretReaderTest.java) in `factory-test-contracts`, [AwsSecretReaderIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/AwsSecretReaderIT.java) in `backends/factory-aws` and [GcpSecretReaderIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcpSecretReaderIT.java) in `backends/factory-gcp`.

The port it proves is [SecretReader](../adapter/secrets/SecretReader.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. SecretReaderContract uses `Test` in this file.

## Training

1. What is `SecretReaderContract` responsible for?
2. Which tests does `SecretReaderContract` run against each implementation?
3. Which test classes run `SecretReaderContract`?

### Answers

1. What every `SecretReader` adapter must do: read a stored secret back character for character, and a missing one as `null`.
2. `aStoredSecretIsReadExactly`, `aMissingSecretReadsAsNull`.
3. [InMemorySecretReaderTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySecretReaderTest.java) in `factory-test-contracts`, [AwsSecretReaderIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/AwsSecretReaderIT.java) in `backends/factory-aws` and [GcpSecretReaderIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcpSecretReaderIT.java) in `backends/factory-gcp`. Each extends it and supplies its own subject.
