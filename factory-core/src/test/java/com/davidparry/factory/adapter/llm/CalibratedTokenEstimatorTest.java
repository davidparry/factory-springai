package com.davidparry.factory.adapter.llm;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.model.TokenEstimator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CalibratedTokenEstimatorTest {

    private static final TokenEstimator ONE_PER_CHAR = String::length;

    /**
     * Two observed prompts are fewer than the warm-up needs, so the estimate is the local count
     * times the profile's multiplier.
     */
    @Test
    void usesTheProfilesMultiplierUntilEnoughCallsAreObserved() {
        CalibratedTokenEstimator estimator = new CalibratedTokenEstimator(ONE_PER_CHAR, 1.3);
        estimator.observe(1000, 1100);
        estimator.observe(1000, 1100);

        assertThat(estimator.multiplier()).isEqualTo(1.3);
        assertThat(estimator.estimate("x".repeat(100))).isEqualTo(130);
        assertThat(estimator.raw("x".repeat(100))).isEqualTo(100);
    }

    @Test
    void thenFollowsWhatTheProviderReportsWithAMargin() {
        CalibratedTokenEstimator estimator = new CalibratedTokenEstimator(ONE_PER_CHAR, 1.3);
        for (int i = 0; i < CalibratedTokenEstimator.WARM_UP_CALLS; i++) {
            estimator.observe(1000, 1100);
        }

        assertThat(estimator.multiplier()).isCloseTo(1.1 * CalibratedTokenEstimator.MARGIN,
                org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void neverEstimatesBelowTheLocalCount() {
        CalibratedTokenEstimator estimator = new CalibratedTokenEstimator(ONE_PER_CHAR, 1.0);
        for (int i = 0; i < 5; i++) {
            estimator.observe(1000, 600);
        }

        assertThat(estimator.multiplier()).isEqualTo(1.0);
    }

    @Test
    void ignoresPromptsTooSmallToMeasureAndMissingReports() {
        CalibratedTokenEstimator estimator = new CalibratedTokenEstimator(ONE_PER_CHAR, 1.2);
        for (int i = 0; i < 10; i++) {
            estimator.observe(CalibratedTokenEstimator.MIN_SAMPLE_TOKENS - 1, 500);
            estimator.observe(1000, 0);
        }

        assertThat(estimator.multiplier()).isEqualTo(1.2);
    }

    @Test
    void refusesANonPositiveMultiplier() {
        assertThatIllegalArgumentException().isThrownBy(() -> new CalibratedTokenEstimator(ONE_PER_CHAR, 0));
    }

    /**
     * {@link JTokkitTokenEstimator} counts no tokens for null or empty text, and 8 to 16 for a
     * nine-word sentence.
     */
    @Test
    void theJTokkitEstimatorCountsNothingForNothing() {
        JTokkitTokenEstimator jtokkit = new JTokkitTokenEstimator();

        assertThat(jtokkit.estimate(null)).isZero();
        assertThat(jtokkit.estimate("")).isZero();
        assertThat(jtokkit.estimate("The billing service must reject refunds over the limit.")).isBetween(8, 16);
    }
}
