package com.davidparry.factory.golden;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The golden readiness cases against the verdict the readiness step keeps: the model's reply, read
 * as a {@link ReadinessVerdict} and held to the {@link ReadinessGuard}. The pass scenarios run the
 * same replies through the Embabel agent.
 */
class GoldenSetTest {

    private final ReadinessGuard guard = new ReadinessGuard();

    @Test
    void anUnknownStatusFailsWhenTheCaseIsLoaded() {
        assertThatThrownBy(() -> GoldenCases.load("golden/broken/unknown-status.json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown status")
                .hasMessageContaining("SHIPPED");
    }

    @Test
    void eachCasePassesWhenTheReplyMeetsIt() {
        for (GoldenCase golden : GoldenCases.readiness()) {
            ReadinessVerdict verdict = judge(reply(golden, golden.requiredCitations()));
            assertThat(golden.satisfiedBy(verdict)).as(golden.name()).isTrue();
        }
    }

    /**
     * {@link GoldenCase#satisfiedBy} needs both the case's status and every acceptance criterion the case
     * requires, so a READY verdict that cites none of them fails the case.
     */
    @Test
    void aReadyReplyThatDropsARequiredCitationFailsTheCase() {
        GoldenCase golden = GoldenCases.readyCited();
        ReadinessVerdict verdict = judge(reply(golden, List.of()));
        assertThat(golden.satisfiedBy(verdict)).isFalse();
    }

    private ReadinessVerdict judge(String reply) {
        return this.guard.verify(JsonFixtures.MAPPER.readValue(reply, ReadinessVerdict.class));
    }

    static String reply(GoldenCase golden, List<String> citations) {
        String cited = citations.stream().map(id -> "\"" + id + "\"").reduce((left, right) -> left + "," + right)
                .map(ids -> "[" + ids + "]").orElse("[]");
        String missing = golden.status().name().equals("READY") ? "[]" : "[\"currency\"]";
        return "{\"status\":\"" + golden.status().name() + "\",\"confidence\":0.9,\"missing\":" + missing
                + ",\"criteriaChecklist\":" + cited + ",\"rationale\":\"cited\"}";
    }
}
