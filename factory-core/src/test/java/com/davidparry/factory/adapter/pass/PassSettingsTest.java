package com.davidparry.factory.adapter.pass;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class PassSettingsTest {

    @Test
    void theDefaultsGiveThreeTriesThreeRoundsAndHalfAnHour() {
        assertThat(PassSettings.DEFAULTS).isEqualTo(new PassSettings(3, 3, Duration.ofMinutes(30)));
    }

    @Test
    void aRunNeedsATryARoundAndAPositiveDuration() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PassSettings(0, 3, Duration.ofMinutes(1)))
                .withMessage("A step gets at least one try, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> new PassSettings(1, 0, Duration.ofMinutes(1)))
                .withMessage("A run gets at least one clarification round, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> new PassSettings(1, 1, Duration.ZERO))
                .withMessage("A run needs a positive max-duration, not PT0S");
        assertThatNullPointerException().isThrownBy(() -> new PassSettings(1, 1, null)).withMessage("maxDuration");
    }
}
