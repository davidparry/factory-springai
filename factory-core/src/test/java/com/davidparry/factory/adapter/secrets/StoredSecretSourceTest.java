package com.davidparry.factory.adapter.secrets;

import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StoredSecretSourceTest {

    private final StoredSecretSource secrets = new StoredSecretSource(
            Map.of("openai-key", "sk-test", "blank-key", " ")::get);

    @Test
    void aStoredSecretResolvesToItsValue() {
        assertThat(this.secrets.resolve("openai-key")).isEqualTo("sk-test");
    }

    @Test
    void aMissingOrBlankSecretFailsTheWayAMissingVariableDoes() {
        assertThatThrownBy(() -> this.secrets.resolve("anthropic-key")).isInstanceOf(IllegalStateException.class)
            .hasMessage("secret anthropic-key is not set");
        assertThatThrownBy(() -> this.secrets.resolve("blank-key")).isInstanceOf(IllegalStateException.class)
            .hasMessage("secret blank-key is not set");
    }

    @Test
    void aSecretNeedsAName() {
        assertThatThrownBy(() -> this.secrets.resolve(" ")).isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A secret needs a name");
        assertThatThrownBy(() -> this.secrets.resolve(null)).isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A secret needs a name");
    }
}
