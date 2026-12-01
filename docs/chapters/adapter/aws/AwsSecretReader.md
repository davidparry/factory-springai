# AwsSecretReader

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsSecretReader.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsSecretReader.java).

## The type

The `SecretReader` on Secrets Manager: reads the string value of the secret with the given name. A missing name is reported as absent, so the caller fails the same way it does for a missing environment variable. The application only reads secrets: a deployment stores each one beforehand.

Public surface:

- `AwsSecretReader(AwsEndpoint endpoint)`
- `String read(String name)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `SecretsManagerClient`.** Reads one named secret. A missing secret fails the same way a missing environment variable fails. AwsSecretReader uses `SecretsManagerClient` in this file.

## Training

1. What is `AwsSecretReader` responsible for?
2. Which methods does `AwsSecretReader` expose?
3. Which suite tests `AwsSecretReader`?

### Answers

1. The `SecretReader` on Secrets Manager: reads the string value of the secret with the given name.
2. `read`, `close`.
3. [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/AwsSecretReaderIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/AwsSecretReaderIT.java) runs the 2 tests of [SecretReaderContract](../../contract/SecretReaderContract.md) against `AwsSecretReader`.
