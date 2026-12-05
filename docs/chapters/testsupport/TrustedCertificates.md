# TrustedCertificates

Package `com.davidparry.factory.testsupport`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/testsupport/TrustedCertificates.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/testsupport/TrustedCertificates.java).

## The type

An emulator's self-signed certificate added to the JVM's default trust store, next to the JDK's own CAs, so a client that only takes the default trust store, such as the Cosmos DB SDK, verifies the emulator the way it verifies Azure. Call `trust` before such a client is built.

Public surface:

- `static void trust(String alias, String pem)`: Trusts every certificate in the PEM text from now on, under the alias and a counter.

## Training

1. What is `TrustedCertificates` responsible for?
2. Which methods does `TrustedCertificates` expose?
3. What does the test `aTrustedCertificateJoinsTheJdkAuthoritiesInTheDefaultTrustStore` cover?

### Answers

1. An emulator's self-signed certificate added to the JVM's default trust store, next to the JDK's own CAs, so a client that only takes the default trust store, such as the Cosmos DB SDK, verifies the emulator the way it verifies Azure.
2. `trust`.
3. `aTrustedCertificateJoinsTheJdkAuthoritiesInTheDefaultTrustStore` in [factory-test-contracts/src/test/java/com/davidparry/factory/testsupport/TrustedCertificatesTest.java](../../../factory-test-contracts/src/test/java/com/davidparry/factory/testsupport/TrustedCertificatesTest.java) is the first test of `TrustedCertificates`. It exercises the behavior named by that method: a trusted certificate joins the jdk authorities in the default trust store. Other tests in that file: `textWithoutACertificateIsRefused`, `aCertificateThatDoesNotParseIsRefused`, `aTrustStoreThatCannotBeWrittenIsReported`.
