package com.davidparry.factory.adapter.secrets;

import java.util.Objects;

import com.davidparry.factory.domain.run.SecretSource;

/**
 * Resolves a named secret through the secrets backend's {@link SecretReader}. A missing or blank
 * secret fails the same way a missing environment variable does.
 */
public final class StoredSecretSource implements SecretSource {

    private final SecretReader reader;

    public StoredSecretSource(SecretReader reader) {
        this.reader = Objects.requireNonNull(reader, "reader");
    }

    @Override
    public String resolve(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A secret needs a name");
        }
        String value = this.reader.read(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("secret " + name + " is not set");
        }
        return value;
    }
}
