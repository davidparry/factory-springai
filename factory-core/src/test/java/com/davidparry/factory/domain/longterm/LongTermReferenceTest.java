package com.davidparry.factory.domain.longterm;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class LongTermReferenceTest {

    @Test
    void aReferenceNeedsATopicAConfidenceInRangeAndAnEagerLimitOfZeroOrMore() {
        assertThatIllegalArgumentException().isThrownBy(() -> reference(" ", 0.5, 3)).withMessageContaining("needs a topic");
        assertThatIllegalArgumentException().isThrownBy(() -> reference(null, 0.5, 3));
        assertThatIllegalArgumentException().isThrownBy(() -> reference("conventions", 0.5, -1))
                .withMessageContaining("cannot be negative");
        assertThatIllegalArgumentException().isThrownBy(() -> reference("conventions", 1.5, 3))
                .withMessageContaining("[0, 1]");
        assertThatIllegalArgumentException().isThrownBy(() -> reference("conventions", -0.1, 3))
                .withMessage("min-confidence lies in [0, 1], not -0.1");
    }

    @Test
    void noTypesMeansEveryTypeAndTheTopicIsTrimmed() {
        LongTermReference reference = reference("  conventions ", 0.5, 0);

        assertThat(reference.topic()).isEqualTo("conventions");
        assertThat(reference.types()).containsExactlyInAnyOrder(KnowledgeType.values());
        assertThat(reference.staged()).isFalse();
    }

    /** A staged block waits for its agent to be named; a search tool it added would not wait. */
    @Test
    void aStagedReferenceAddsNoSearchTool() {
        assertThat(new LongTermReference("conventions", Set.of(), 0.5, PropositionQuery.Order.IMPORTANCE, 5, false,
                true).staged()).isTrue();
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference("conventions", Set.of(), 0.5,
                PropositionQuery.Order.IMPORTANCE, 5, true, true))
                .withMessage("A staged long-term block cannot add the search tool");
    }

    private static LongTermReference reference(String topic, double minConfidence, int eagerLimit) {
        return new LongTermReference(topic, Set.of(), minConfidence, PropositionQuery.Order.EFFECTIVE_CONFIDENCE,
                eagerLimit, false);
    }
}
