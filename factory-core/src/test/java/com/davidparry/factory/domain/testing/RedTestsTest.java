package com.davidparry.factory.domain.testing;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class RedTestsTest {

    @Test
    void nullConstructorArgumentsNormalizeToEmptyCollectionsAndNoFingerprint() {
        RedTests empty = new RedTests(null, null, null, null, null, null);

        assertThat(empty.files()).isEmpty();
        assertThat(empty.stubs()).isEmpty();
        assertThat(empty.members()).isEmpty();
        assertThat(empty.run()).isNull();
        assertThat(empty.runs()).isEmpty();
        assertThat(empty.fingerprint()).isEmpty();
    }

    @Test
    void olderOutputsWithoutObservedEvidenceStillDecode() {
        RedTests older = JsonFixtures.MAPPER.readValue("""
                {"files":[],"stubs":[],"run":null}
                """, RedTests.class);

        assertThat(older).isEqualTo(new RedTests(List.of(), List.of(), null));
    }
}
