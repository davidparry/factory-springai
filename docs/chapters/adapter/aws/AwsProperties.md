# AwsProperties

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsProperties.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsProperties.java).

## The type

`factory.aws`: the region, credentials and endpoint the AWS adapters use. The region defaults to `us-east-1`; left empty, the endpoint is the region's own and the credentials come from the SDK's default chain, as in production. Tests set all four to Floci's.

Annotations: `@ConfigurationProperties("factory.aws")`.

Public surface:

- `String getEndpoint()`
- `void setEndpoint(String endpoint)`
- `String getRegion()`
- `void setRegion(String region)`
- `String getAccessKey()`
- `void setAccessKey(String accessKey)`
- `String getSecretKey()`
- `void setSecretKey(String secretKey)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. AwsProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `AwsProperties` responsible for?
2. Which methods does `AwsProperties` expose?
3. What does the test `leftEmptyTheAdaptersUseTheRegionsEndpointAndTheDefaultChain` cover?

### Answers

1. `factory.aws`: the region, credentials and endpoint the AWS adapters use.
2. `getEndpoint`, `setEndpoint`, `getRegion`, `setRegion`, `getAccessKey`, `setAccessKey`, `getSecretKey`, `setSecretKey`.
3. `leftEmptyTheAdaptersUseTheRegionsEndpointAndTheDefaultChain` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/AwsPropertiesTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/AwsPropertiesTest.java) is the first test of `AwsProperties`. It exercises the behavior named by that method: left empty the adapters use the regions endpoint and the default chain. Other tests in that file: `anEmulatorIsNamedUnderFactoryAws`.
