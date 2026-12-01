package com.davidparry.factory.contract;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.secrets.SecretReader;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every {@link SecretReader} adapter must do: read a stored secret back character for
 * character, and a missing one as {@code null}. Each adapter's test extends this class, supplies a
 * reader through {@link #newReader} and stores the secrets it reads through {@link #store}.
 */
public abstract class SecretReaderContract {

    /** A reader of the backend {@link #store} writes to. */
    protected abstract SecretReader newReader();

    /** Stores a secret the way an operator would, outside the application. */
    protected abstract void store(String name, String value);

    @Test
    void aStoredSecretIsReadExactly() {
        String name = unique("secret");
        store(name, "sk-test_€/+==");

        assertThat(newReader().read(name)).isEqualTo("sk-test_€/+==");
    }

    @Test
    void aMissingSecretReadsAsNull() {
        assertThat(newReader().read(unique("secret"))).isNull();
    }
}
