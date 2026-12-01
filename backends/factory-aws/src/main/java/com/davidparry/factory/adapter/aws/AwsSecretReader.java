package com.davidparry.factory.adapter.aws;

import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.ResourceNotFoundException;

import com.davidparry.factory.adapter.secrets.SecretReader;

/**
 * The {@link SecretReader} on Secrets Manager: reads the string value of the secret with the given
 * name. A missing name is reported as absent, so the caller fails the same way it does for a
 * missing environment variable. The application only reads secrets: a deployment stores each one
 * beforehand.
 */
public final class AwsSecretReader implements SecretReader, AutoCloseable {

    private final SecretsManagerClient secrets;

    public AwsSecretReader(AwsEndpoint endpoint) {
        this.secrets = endpoint.client(SecretsManagerClient.builder());
    }

    @Override
    public String read(String name) {
        try {
            return this.secrets.getSecretValue(request -> request.secretId(name)).secretString();
        }
        catch (ResourceNotFoundException missing) {
            return null;
        }
    }

    @Override
    public void close() {
        this.secrets.close();
    }
}
