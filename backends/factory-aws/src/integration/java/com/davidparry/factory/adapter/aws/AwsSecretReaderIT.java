package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

import com.davidparry.factory.adapter.secrets.SecretReader;
import com.davidparry.factory.contract.SecretReaderContract;

class AwsSecretReaderIT extends SecretReaderContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected SecretReader newReader() {
        return this.opened.add(new AwsSecretReader(FlociAws.endpoint()));
    }

    @Override
    protected void store(String name, String value) {
        try (SecretsManagerClient secrets = FlociAws.endpoint().client(SecretsManagerClient.builder())) {
            secrets.createSecret(request -> request.name(name).secretString(value));
        }
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
