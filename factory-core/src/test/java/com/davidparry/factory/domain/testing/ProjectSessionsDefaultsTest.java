package com.davidparry.factory.domain.testing;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.BoardView;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectSessionsDefaultsTest {

    @Test
    void aHostWithoutACheckoutAdapterAttestsToNothing() {
        ProjectSessions sessions = new ProjectSessions() {
        };

        assertThat(sessions.deliveryFingerprint((BoardView) null)).isEmpty();
        assertThat(sessions.inspect(null).checkouts()).isEmpty();
    }
}
