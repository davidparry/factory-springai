package com.davidparry.factory.adapter.agent;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.domain.readiness.ReadinessStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.tuple;

class GoldenSetResourcesTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void theReadinessCasesShipWithTheFactory() {
        assertThat(GoldenSet.readiness(JSON)).extracting(GoldenCase::name, GoldenCase::status).containsExactly(
                tuple("ready-cited", ReadinessStatus.READY),
                tuple("needs-clarification", ReadinessStatus.NEEDS_CLARIFICATION));
    }

    @Test
    void aCaseThatIsMissingFailsItsLoad() {
        assertThatIllegalStateException().isThrownBy(() -> GoldenSet.load(JSON, "golden/readiness/absent.json"))
                .withMessage("Missing golden case golden/readiness/absent.json");
    }

    @Test
    void aCaseThatCannotBeReadFailsItsLoad() {
        ClassLoader unreadable = new ClassLoader(null) {

            @Override
            public InputStream getResourceAsStream(String name) {
                return new ByteArrayInputStream("{\"name\":\"x\",\"status\":\"READY\"}".getBytes(StandardCharsets.UTF_8)) {

                    @Override
                    public void close() throws IOException {
                        throw new IOException("the disk went away");
                    }
                };
            }
        };

        assertThatIllegalStateException().isThrownBy(() -> GoldenSet.load(JSON, "golden/readiness/x.json", unreadable))
                .withMessage("Could not read golden/readiness/x.json")
                .withRootCauseInstanceOf(IOException.class);
    }

    @Test
    void aCaseThatIsNotJsonFailsItsLoad() {
        ClassLoader garbled = new ClassLoader(null) {

            @Override
            public InputStream getResourceAsStream(String name) {
                return new ByteArrayInputStream("{\"name\":".getBytes(StandardCharsets.UTF_8));
            }
        };

        assertThatIllegalStateException().isThrownBy(() -> GoldenSet.load(JSON, "golden/readiness/y.json", garbled))
                .withMessage("Could not read golden/readiness/y.json");
    }
}
