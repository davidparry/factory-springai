# S3ObjectStore

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/S3ObjectStore.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/S3ObjectStore.java).

## The type

The `ObjectStore` on S3 for the run archive: the bucket is named on each call, the key is the work id and the body is the completed run's board snapshot. A write that finds no bucket creates it in the client's region and writes again, so a bucket made beforehand needs no permission to create one. With an endpoint override, as for an emulator, buckets are addressed path-style, since an emulator's buckets have no DNS names.

Public surface:

- `S3ObjectStore(AwsEndpoint endpoint)`
- `void put(String bucket, String key, String body)`
- `Optional<String> get(String bucket, String key)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `RequestBody`.** The bytes of one S3 put. The archive stores the board snapshot as that body. S3ObjectStore uses `RequestBody` in this file.
- **AWS SDK `Region`.** An AWS region by its id. AwsEndpoint gives each client its region, and S3ObjectStore creates a bucket outside us-east-1 with its region as the location constraint. S3ObjectStore uses `Region` in this file.
- **AWS SDK `S3Client`.** One bucket, addressed by its DNS name on AWS and path-style on an emulator such as Floci. Outside us-east-1 a new bucket is created with the region as its location constraint, which S3 requires. The object is the completed board snapshot for one work. S3ObjectStore uses `S3Client` in this file.
- **AWS SDK `S3Configuration`.** Turns on path-style access when the client has an endpoint override. S3ObjectStore uses `S3Configuration` in this file.

## Training

1. What is `S3ObjectStore` responsible for?
2. Which methods does `S3ObjectStore` expose?
3. What does the test `aMissingBucketIsCreatedInTheRegionThenWrittenAgain` cover?

### Answers

1. The `ObjectStore` on S3 for the run archive: the bucket is named on each call, the key is the work id and the body is the completed run's board snapshot.
2. `put`, `get`, `close`.
3. `aMissingBucketIsCreatedInTheRegionThenWrittenAgain` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/S3ObjectStoreTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/S3ObjectStoreTest.java): Answers the first write with `NoSuchBucket`, then checks that the bucket is created with `eu-west-1` as its location and the write is sent again. Other tests in that file: `aBucketThatIsThereIsNeverCreated`, `inUsEast1TheBucketIsCreatedWithoutALocation`, `aMissingBucketKnownOnlyByItsErrorCodeIsCreatedToo`, `aBucketAnotherWriterCreatedFirstIsWrittenTo`, `anyOtherRefusalIsNotRetried`, `aRefusalWithoutErrorDetailsIsNotRetried`, `withoutAnEndpointOverrideTheStoreTalksToS3Itself`. Tests in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/S3ObjectStoreIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/S3ObjectStoreIT.java): `aBucketIsCreatedOutsideUsEast1`. [S3ObjectStoreIT](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/S3ObjectStoreIT.java) also runs the 6 tests of [ObjectStoreContract](../../contract/ObjectStoreContract.md).
