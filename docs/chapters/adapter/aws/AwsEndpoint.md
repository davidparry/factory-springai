# AwsEndpoint

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsEndpoint.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsEndpoint.java).

## The type

The region, credentials and endpoint one AWS adapter uses. A null endpoint leaves the SDK on the region's own endpoints, and null keys leave it on its default credential chain: system properties, environment, web identity, profile, then the container or instance role. Floci supplies an endpoint and keys in tests. Clients built from keys ignore the machine's AWS profile, so a local `use_fips_endpoint` value cannot stop the emulator clients from building.

Public surface:

- `AwsEndpoint(URI endpoint, String region, String accessKey, String secretKey)`
- `static AwsEndpoint of(String endpoint, String region, String accessKey, String secretKey)`: Blank values mean none: no endpoint override, or no keys.
- `<B extends AwsClientBuilder<B, C>, C> B apply(B builder)`: Gives an SDK client builder the region and, when set, the endpoint override and the keys.
- `<B extends AwsClientBuilder<B, C>, C> C client(B builder)`: Builds the client `apply` sets up.
- `String toString()`: Leaves the secret key out, so an endpoint can be logged.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK client setup.** AwsClientBuilder, Region, StaticCredentialsProvider, and ProfileFile build one client. Without an endpoint the SDK resolves the region's own; without keys it uses its default credential chain, which reads the AWS profile and, through the sts module, a web identity token as on EKS. With keys, AwsEndpoint supplies an empty profile so a machine-local use_fips_endpoint value cannot stop the emulator clients from building. `AwsEndpoint.apply` uses `AwsClientBuilder`.
- **AWS SDK `Region`.** An AWS region by its id. AwsEndpoint gives each client its region, and S3ObjectStore creates a bucket outside us-east-1 with its region as the location constraint. AwsEndpoint uses `Region` in this file.

## Training

1. What is `AwsEndpoint` responsible for?
2. Which methods does `AwsEndpoint` expose?
3. What does the test `withoutAnEndpointOrKeysTheSdkPicksTheRegionsEndpointAndItsDefaultChain` cover?

### Answers

1. The region, credentials and endpoint one AWS adapter uses.
2. `of`, `apply`, `client`, `toString`.
3. `withoutAnEndpointOrKeysTheSdkPicksTheRegionsEndpointAndItsDefaultChain` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/AwsEndpointTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/AwsEndpointTest.java): Builds a client the way production does: no endpoint override and no static keys. Without keys the SDK reads the AWS profile, so the machine's own is swapped for an empty one. Other tests in that file: `anEmulatorEndpointAndItsKeysAreUsedAsGiven`, `oneKeyWithoutTheOtherIsRefused`, `aRegionIsRequired`, `theSecretKeyIsNeverPrinted`, `theStsModuleIsThereForWebIdentity`.
