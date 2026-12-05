package com.davidparry.factory.observability;

import io.micrometer.core.instrument.Tags;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppMetersTest {

    @Test
    void aGuardrailTagLeftBlankOrOutReadsNone() {
        assertThat(AppMeters.guardrailTags("tool-max", " ", null, "", AppMeters.REFUSED)).isEqualTo(Tags.of("rule",
                "tool-max", "step", AppMeters.NONE, "model", AppMeters.NONE, "tool", AppMeters.NONE, "outcome",
                AppMeters.REFUSED));
        assertThat(AppMeters.guardrailTags("tool-max", "design.components", "qwen3:8b-q4_K_M", AppMeters.REFUSED))
                .contains(io.micrometer.core.instrument.Tag.of("step", "design.components"),
                        io.micrometer.core.instrument.Tag.of("tool", AppMeters.NONE));
    }
}
