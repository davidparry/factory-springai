package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.agent.ContextSettings;

import static org.assertj.core.api.Assertions.assertThat;

class ContextPropertiesTest {

    @Test
    void unsetKeysTakeTheDefaultsAndSetOnesAreKept() {
        assertThat(new ContextProperties(null, null, null, null, null).toSettings())
                .isEqualTo(ContextSettings.defaults());
        assertThat(new ContextProperties(500, 3, 128, 0.4, 100).toSettings())
                .isEqualTo(new ContextSettings(500, 3, 128, 0.4, 100));
    }
}
