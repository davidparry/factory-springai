package com.davidparry.factory.config;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ImprovementPropertiesTest {

    @Test
    void aReplayIsKeptNinetyDaysUnlessSetOtherwise() {
        ImprovementProperties properties = new ImprovementProperties();
        assertThat(properties.getRetentionDays()).isEqualTo(90);
        assertThat(properties.retention()).isEqualTo(Duration.ofDays(90));

        properties.setRetentionDays(7);

        assertThat(properties.getRetentionDays()).isEqualTo(7);
        assertThat(properties.retention()).isEqualTo(Duration.ofDays(7));
    }
}
