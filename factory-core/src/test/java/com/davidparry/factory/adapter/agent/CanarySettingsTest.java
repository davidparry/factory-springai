package com.davidparry.factory.adapter.agent;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class CanarySettingsTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    @Test
    void theDefaultsSpendAHundredThousandTokensADayAndLookEveryMinute() {
        assertThat(CanarySettings.defaults()).isEqualTo(new CanarySettings(100_000, Duration.ofMinutes(30),
                Duration.ofHours(1), 5, Duration.ofMinutes(10), MINUTE));
    }

    @Test
    void everyLimitIsPositive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CanarySettings(0, MINUTE, MINUTE, 5, MINUTE, MINUTE))
                .withMessage("factory.canary.daily-tokens must be positive, not 0");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CanarySettings(1, MINUTE, MINUTE, 0, MINUTE, MINUTE))
                .withMessage("factory.canary.spike must be positive, not 0");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CanarySettings(1, Duration.ZERO, MINUTE, 5, MINUTE, MINUTE))
                .withMessage("factory.canary.cool-down must be positive, not PT0S");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CanarySettings(1, MINUTE, MINUTE.negated(), 5, MINUTE, MINUTE))
                .withMessage("factory.canary.idle-after must be positive, not PT-1M");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CanarySettings(1, MINUTE, MINUTE, 5, Duration.ZERO, MINUTE))
                .withMessage("factory.canary.spike-window must be positive, not PT0S");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CanarySettings(1, MINUTE, MINUTE, 5, MINUTE, Duration.ZERO))
                .withMessage("factory.canary.poll must be positive, not PT0S");
        assertThatNullPointerException()
                .isThrownBy(() -> new CanarySettings(1, null, MINUTE, 5, MINUTE, MINUTE))
                .withMessage("cool-down");
    }
}
