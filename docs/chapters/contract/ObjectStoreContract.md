# ObjectStoreContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/ObjectStoreContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ObjectStoreContract.java).

## The type

What every `ObjectStore` adapter must do: read back what was written, character for character, let a second write to a key replace the first, and keep keys that share a prefix apart. Each adapter's test extends this class and supplies a store through `newStore`, and every test writes to a bucket of its own. A bucket is created by the first write to it, and reading what was never written is empty, not an error.

Package-private and protected members:

- `protected abstract ObjectStore newStore()`: A store on the backend under test.

Tests every implementation runs:

- `aWrittenObjectIsReadBack`: A written object is read back.
- `aKeyNeverWrittenReadsEmpty`: A key never written reads empty.
- `aBucketNeverWrittenReadsEmpty`: A bucket never written reads empty.
- `aSecondWriteReplacesTheFirst`: A second write replaces the first.
- `keysSharingAPrefixAreKeptApart`: Keys sharing a prefix are kept apart.
- `textKeepsItsExactCharacters`: Text keeps its exact characters.

Run by [InMemoryObjectStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryObjectStoreTest.java) in `factory-test-contracts`, [S3ObjectStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/S3ObjectStoreIT.java) in `backends/factory-aws` and [GcsObjectStoreIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcsObjectStoreIT.java) in `backends/factory-gcp`.

The port it proves is [ObjectStore](../adapter/archive/ObjectStore.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. ObjectStoreContract uses `Test` in this file.

## Training

1. What is `ObjectStoreContract` responsible for?
2. Which tests does `ObjectStoreContract` run against each implementation?
3. Which test classes run `ObjectStoreContract`?

### Answers

1. What every `ObjectStore` adapter must do: read back what was written, character for character, let a second write to a key replace the first, and keep keys that share a prefix apart.
2. `aWrittenObjectIsReadBack`, `aKeyNeverWrittenReadsEmpty`, `aBucketNeverWrittenReadsEmpty`, `aSecondWriteReplacesTheFirst`, `keysSharingAPrefixAreKeptApart`, `textKeepsItsExactCharacters`.
3. [InMemoryObjectStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryObjectStoreTest.java) in `factory-test-contracts`, [S3ObjectStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/S3ObjectStoreIT.java) in `backends/factory-aws` and [GcsObjectStoreIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcsObjectStoreIT.java) in `backends/factory-gcp`. Each extends it and supplies its own subject.
