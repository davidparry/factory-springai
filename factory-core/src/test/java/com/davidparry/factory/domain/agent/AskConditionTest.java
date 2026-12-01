package com.davidparry.factory.domain.agent;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AskConditionTest {

    @Test
    void aTriesRuleNeedsATryAndCountsEveryCountableKindUnlessItNamesSome() {
        assertThat(new AskCondition.Tries(3, null).kinds()).isEqualTo(AskCondition.COUNTABLE);
        assertThat(new AskCondition.Tries(3, Set.of("semantic")).kinds()).containsExactly("semantic");
        assertThatIllegalArgumentException().isThrownBy(() -> new AskCondition.Tries(0, Set.of()))
                .withMessage("A tries rule needs at least 1 try, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> new AskCondition.Tries(3, Set.of("fatal")))
                .withMessage("A tries rule counts only semantic and transient failures, not [fatal]");
    }
}
