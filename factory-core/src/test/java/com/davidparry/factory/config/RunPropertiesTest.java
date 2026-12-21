package com.davidparry.factory.config;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.run.RunLimits;

import static org.assertj.core.api.Assertions.assertThat;

class RunPropertiesTest {

    @Test
    void aSettingLeftOutKeepsItsDefault() {
        RunProperties none = new RunProperties(null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null);

        assertThat(none.toLimits()).isEqualTo(RunLimits.defaults());
        assertThat(none.toRetryPolicy()).isEqualTo(RetryPolicy.defaults());
        assertThat(none.passLease()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void eachSettingIsTheLimitRetryOrLeaseItNames() {
        RunProperties set = new RunProperties(8, 1_000L, Duration.ofMinutes(5), 2, 3, Duration.ofMinutes(1), 4, 5, 6,
                7, Duration.ofMillis(100), 1.5, Duration.ofSeconds(2), List.of("decisions"), Duration.ofSeconds(9), 3, 4);

        assertThat(set.toLimits())
                .isEqualTo(new RunLimits(8, 1_000, Duration.ofMinutes(5), 2, 3, List.of("decisions"), 3, 4));
        assertThat(set.toRetryPolicy()).isEqualTo(new RetryPolicy(4, 5, 6, 7, Duration.ofMillis(100), 1.5,
                Duration.ofSeconds(2), Duration.ofMinutes(1)));
        assertThat(set.passLease()).isEqualTo(Duration.ofSeconds(9));
    }
}
