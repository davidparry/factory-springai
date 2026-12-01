package com.davidparry.factory.domain.agent;

import java.time.Instant;
import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.model.TokenEstimator;

import static org.assertj.core.api.Assertions.assertThat;

class LongTermCandidatesTest {

    private static final TokenEstimator ESTIMATOR = text -> text.length() / 4;

    @Test
    void aPropositionIsAnOptionalCandidateInTheLongTermSection() {
        Proposition answer = Proposition.stated(new ContextId("product:billing"), "qa:currency", "Q: currency? A: EUR",
                KnowledgeType.PROCEDURAL, 1.0, 0.8, 0, true, null, "human:human", Instant.EPOCH)
                .withId(UUID.fromString("00000000-0000-0000-0000-000000000007"));

        assertThat(LongTermCandidates.of(List.of(answer), ESTIMATOR)).singleElement().satisfies(candidate -> {
            assertThat(candidate.id()).isEqualTo("p00000000-0000-0000-0000-000000000007");
            assertThat(candidate.section()).isEqualTo(LongTermCandidates.SECTION);
            assertThat(candidate.text()).isEqualTo("Q: currency? A: EUR");
            assertThat(candidate.priority()).as("the board's own memory is cut later").isEqualTo(ReadPriority.OPTIONAL);
            assertThat(candidate.tokens()).isEqualTo(ESTIMATOR.estimate("Q: currency? A: EUR") + 2);
        });
    }

    @Test
    void onlyPropositionCandidatesMapBackToPropositions() {
        UUID twelve = UUID.fromString("00000000-0000-0000-0000-00000000000c");
        UUID seven = UUID.fromString("00000000-0000-0000-0000-000000000007");
        assertThat(LongTermCandidates.propositionIds(List.of("e3", "p", "pX", "p" + twelve, "p" + seven)))
                .containsExactly(twelve, seven);
    }
}
