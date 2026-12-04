package com.davidparry.factory.adapter.aws;

import java.util.Objects;
import java.util.Optional;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import com.davidparry.factory.adapter.archive.ObjectStore;

/**
 * The {@link ObjectStore} on S3 for the run archive: the bucket is named on each call, the key is
 * the work id and the body is a summary of the completed run and its blackboard. A write that finds
 * no bucket creates it in the client's region and writes again, so a bucket made beforehand needs
 * no permission to create one. With an endpoint override, as for an emulator, buckets are addressed
 * path-style, since an emulator's buckets have no DNS names.
 */
public final class S3ObjectStore implements ObjectStore, AutoCloseable {

    private final S3Client s3;

    private final String region;

    public S3ObjectStore(AwsEndpoint endpoint) {
        this(endpoint.apply(S3Client.builder())
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(endpoint.endpoint() != null).build())
                .build(), endpoint.region());
    }

    S3ObjectStore(S3Client s3, String region) {
        this.s3 = Objects.requireNonNull(s3, "s3");
        this.region = Objects.requireNonNull(region, "region");
    }

    @Override
    public void put(String bucket, String key, String body) {
        try {
            write(bucket, key, body);
        }
        catch (S3Exception ex) {
            if (!missingBucket(ex)) {
                throw ex;
            }
            create(bucket);
            write(bucket, key, body);
        }
    }

    @Override
    public Optional<String> get(String bucket, String key) {
        try {
            return Optional.of(this.s3.getObjectAsBytes(request -> request.bucket(bucket).key(key)).asUtf8String());
        }
        catch (NoSuchKeyException | NoSuchBucketException missing) {
            return Optional.empty();
        }
    }

    @Override
    public void close() {
        this.s3.close();
    }

    private void write(String bucket, String key, String body) {
        this.s3.putObject(request -> request.bucket(bucket).key(key), RequestBody.fromString(body));
    }

    /** Outside us-east-1, S3 refuses a bucket whose location is not the region it is created in. */
    private void create(String bucket) {
        try {
            this.s3.createBucket(request -> {
                request.bucket(bucket);
                if (!Region.US_EAST_1.id().equals(this.region)) {
                    request.createBucketConfiguration(location -> location.locationConstraint(this.region));
                }
            });
        }
        catch (BucketAlreadyOwnedByYouException already) {
            // Another write created it first.
        }
    }

    private static boolean missingBucket(S3Exception ex) {
        return ex instanceof NoSuchBucketException
                || ex.awsErrorDetails() != null && "NoSuchBucket".equals(ex.awsErrorDetails().errorCode());
    }
}
