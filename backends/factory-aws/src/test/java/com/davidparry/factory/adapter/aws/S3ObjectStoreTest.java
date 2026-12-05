package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.CreateBucketResponse;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** What real S3 does and Floci does not check: who may create a bucket, and in which region. */
class S3ObjectStoreTest {

    private final S3Client s3 = mock(S3Client.class, CALLS_REAL_METHODS);

    @Test
    void aBucketThatIsThereIsNeverCreated() {
        doReturn(PutObjectResponse.builder().build()).when(this.s3).putObject(any(PutObjectRequest.class),
                any(RequestBody.class));

        new S3ObjectStore(this.s3, "eu-west-1").put("factory-runs", "work-1", "requirements");

        verify(this.s3, never()).createBucket(any(CreateBucketRequest.class));
    }

    /**
     * Answers the first write with {@code NoSuchBucket}, then checks that the bucket is created with
     * {@code eu-west-1} as its location and the write is sent again.
     */
    @Test
    void aMissingBucketIsCreatedInTheRegionThenWrittenAgain() {
        missingOnce(NoSuchBucketException.builder().message("missing").build());

        new S3ObjectStore(this.s3, "eu-west-1").put("factory-runs", "work-1", "requirements");

        assertThat(created().createBucketConfiguration().locationConstraintAsString()).isEqualTo("eu-west-1");
        verify(this.s3, times(2)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void inUsEast1TheBucketIsCreatedWithoutALocation() {
        missingOnce(NoSuchBucketException.builder().message("missing").build());

        new S3ObjectStore(this.s3, "us-east-1").put("factory-runs", "work-1", "requirements");

        assertThat(created().createBucketConfiguration()).isNull();
    }

    @Test
    void aMissingBucketKnownOnlyByItsErrorCodeIsCreatedToo() {
        missingOnce(S3Exception.builder()
                .statusCode(404)
                .awsErrorDetails(AwsErrorDetails.builder().errorCode("NoSuchBucket").build())
                .build());

        new S3ObjectStore(this.s3, "eu-west-1").put("factory-runs", "work-1", "requirements");

        assertThat(created().bucket()).isEqualTo("factory-runs");
    }

    @Test
    void aBucketAnotherWriterCreatedFirstIsWrittenTo() {
        missingOnce(NoSuchBucketException.builder().message("missing").build());
        doThrow(BucketAlreadyOwnedByYouException.builder().message("yours").build()).when(this.s3)
                .createBucket(any(CreateBucketRequest.class));

        new S3ObjectStore(this.s3, "eu-west-1").put("factory-runs", "work-1", "requirements");

        verify(this.s3, times(2)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void anyOtherRefusalIsNotRetried() {
        S3Exception denied = (S3Exception) S3Exception.builder()
                .statusCode(403)
                .awsErrorDetails(AwsErrorDetails.builder().errorCode("AccessDenied").build())
                .build();
        doThrow(denied).when(this.s3).putObject(any(PutObjectRequest.class), any(RequestBody.class));

        assertThatThrownBy(() -> new S3ObjectStore(this.s3, "eu-west-1").put("factory-runs", "work-1", "requirements"))
                .isSameAs(denied);
        verify(this.s3, never()).createBucket(any(CreateBucketRequest.class));
    }

    @Test
    void aRefusalWithoutErrorDetailsIsNotRetried() {
        S3Exception refused = (S3Exception) S3Exception.builder().statusCode(500).message("internal").build();
        doThrow(refused).when(this.s3).putObject(any(PutObjectRequest.class), any(RequestBody.class));

        assertThatThrownBy(() -> new S3ObjectStore(this.s3, "eu-west-1").put("factory-runs", "work-1", "requirements"))
                .isSameAs(refused);
        verify(this.s3, never()).createBucket(any(CreateBucketRequest.class));
    }

    @Test
    void withoutAnEndpointOverrideTheStoreTalksToS3Itself() {
        try (S3ObjectStore store = new S3ObjectStore(AwsEndpoint.of(null, "eu-west-1", "test", "test"))) {
            assertThat(store).isNotNull();
        }
    }

    private void missingOnce(Throwable missing) {
        doThrow(missing).doReturn(PutObjectResponse.builder().build()).when(this.s3)
                .putObject(any(PutObjectRequest.class), any(RequestBody.class));
        doReturn(CreateBucketResponse.builder().build()).when(this.s3).createBucket(any(CreateBucketRequest.class));
    }

    private CreateBucketRequest created() {
        ArgumentCaptor<CreateBucketRequest> request = ArgumentCaptor.forClass(CreateBucketRequest.class);
        verify(this.s3).createBucket(request.capture());
        return request.getValue();
    }
}
