package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.archive.ObjectStore;
import com.davidparry.factory.contract.ObjectStoreContract;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

class S3ObjectStoreIT extends ObjectStoreContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected ObjectStore newStore() {
        return this.opened.add(new S3ObjectStore(FlociAws.endpoint()));
    }

    @Test
    void aBucketIsCreatedOutsideUsEast1() {
        AwsEndpoint floci = FlociAws.endpoint();
        ObjectStore store = this.opened.add(new S3ObjectStore(
                new AwsEndpoint(floci.endpoint(), "eu-west-1", floci.accessKey(), floci.secretKey())));
        String bucket = unique("bucket");

        store.put(bucket, "work-1/requirements.md", "requirements");

        assertThat(store.get(bucket, "work-1/requirements.md")).contains("requirements");
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
