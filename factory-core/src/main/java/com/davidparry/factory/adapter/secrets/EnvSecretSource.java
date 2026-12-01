package com.davidparry.factory.adapter.secrets;

import com.davidparry.factory.domain.run.SecretSource;

/** Reads a secret from the process environment. A missing variable fails with its name. */
public final class EnvSecretSource implements SecretSource {

    @Override
    public String resolve(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A secret needs a name");
        }
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("secret " + name + " is not set");
        }
        return value;
    }
}
