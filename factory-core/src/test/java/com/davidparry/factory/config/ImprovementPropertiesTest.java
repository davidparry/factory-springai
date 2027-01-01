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
        assertThat(properties.isEnabled()).isTrue();
        properties.setEnabled(false);
        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getGit().getBase()).isEqualTo("trunk");
        assertThat(properties.getGit().isEnabled()).isFalse();
        assertThat(properties.getGit().getRepository()).isEqualTo("davidparry/factory-springai");
        assertThat(properties.getGit().getTokenSecret()).isEqualTo("factory-github-token");
        assertThat(properties.getGit().getWorkspace()).isEmpty();
        properties.getGit().setEnabled(true);
        properties.getGit().setRepository("acme/factory");
        properties.getGit().setBase("trunk");
        properties.getGit().setTokenSecret("other-token");
        properties.getGit().setWorkspace("/tmp/improve");
        assertThat(properties.getGit().isEnabled()).isTrue();
        assertThat(properties.getGit().getRepository()).isEqualTo("acme/factory");
        assertThat(properties.getGit().getTokenSecret()).isEqualTo("other-token");
        assertThat(properties.getGit().getWorkspace()).isEqualTo("/tmp/improve");
    }
}
