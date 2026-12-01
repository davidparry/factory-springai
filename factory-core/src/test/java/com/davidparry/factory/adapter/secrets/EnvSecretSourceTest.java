package com.davidparry.factory.adapter.secrets;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnvSecretSourceTest {

    private final EnvSecretSource source = new EnvSecretSource();

    @Test
    void aSetVariableResolves() {
        assertThat(this.source.resolve("HOME")).isEqualTo(System.getenv("HOME"));
    }

    @Test
    void aMissingVariableFailsWithItsName() {
        assertThatThrownBy(() -> this.source.resolve("FACTORY_TEST_SECRET_NOT_SET"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("secret FACTORY_TEST_SECRET_NOT_SET is not set");
    }

    @Test
    void aBlankNameIsRefused() {
        assertThatThrownBy(() -> this.source.resolve("  ")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A secret needs a name");
        assertThatThrownBy(() -> this.source.resolve(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A secret needs a name");
    }
}
