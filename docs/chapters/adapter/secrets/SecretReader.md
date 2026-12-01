# SecretReader

Package `com.davidparry.factory.adapter.secrets`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/secrets/SecretReader.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/secrets/SecretReader.java).

## The type

Reads named secrets from one secret store, such as AWS Secrets Manager or Google Secret Manager. A stored secret reads back exactly as stored, and `null` means the name is not there.

Public surface:

- `String read(String name)`: The value stored under `name`, or `null` when there is none.

Implemented by [AwsSecretReader](../aws/AwsSecretReader.md) and [GcpSecretReader](../gcp/GcpSecretReader.md).

The shared test suite for implementations is [SecretReaderContract](../../contract/SecretReaderContract.md).

## Training

1. What is `SecretReader` responsible for?
2. Which methods does `SecretReader` expose?
3. Which classes implement `SecretReader`?

### Answers

1. Reads named secrets from one secret store, such as AWS Secrets Manager or Google Secret Manager.
2. `read`.
3. `AwsSecretReader`, `GcpSecretReader`.
