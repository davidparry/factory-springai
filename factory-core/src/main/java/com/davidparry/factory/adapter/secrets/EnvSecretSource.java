package com.davidparry.factory.adapter.secrets;

import com.davidparry.factory.domain.run.SecretSource;

/** Reads a secret from the process environment. A missing variable fails with its name. */
public final class EnvSecretSource implements SecretSource {

    private final SecretSource environment = new StoredSecretSource(System::getenv);

    @Override
    public String resolve(String name) {
        return this.environment.resolve(name);
    }
}
