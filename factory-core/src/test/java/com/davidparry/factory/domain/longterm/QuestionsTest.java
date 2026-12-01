package com.davidparry.factory.domain.longterm;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionsTest {

    @Test
    void theQuestionIsWhatComesBeforeTheAnswer() {
        assertThat(Questions.in("  Q:  Which region?  A: eu-west-1 ")).isEqualTo("Which region?");
        assertThat(Questions.in("Which region is primary")).as("no answer mark: the whole text")
                .isEqualTo("Which region is primary");
        assertThat(Questions.in("A: only an answer")).isEqualTo("A: only an answer");
    }

    @Test
    void wordingsThatDifferOnlyInCaseSpacingOrEndPunctuationShareASubject() {
        assertThat(Questions.subjectOf("Q: Which   Region?! A: eu")).isEqualTo("qa:which region");
        assertThat(Questions.subjectOf("Q: which region. A: us")).isEqualTo("qa:which region");
    }

    @Test
    void aPropositionsQuestionComesFromItsSubjectWhenThatIsOne() {
        assertThat(Questions.of(proposition("qa:which region", "Q: Where? A: eu"))).isEqualTo("which region");
        assertThat(Questions.of(proposition("work:REQ-1", "Q: Where? A: eu"))).isEqualTo("Where?");
        assertThat(Questions.of(proposition("qa:", "Q: Where? A: eu"))).isEqualTo("Where?");
    }

    @Test
    void shortWordsAreLeftOutUnlessNothingElseIsLeft() {
        assertThat(Questions.wordsOf(proposition("qa:is the retention period set", "x")))
                .containsExactlyInAnyOrder("the", "retention", "period", "set");
        assertThat(Questions.wordsOf(proposition("qa:is it", "x"))).containsExactly("is it");
    }

    private static Proposition proposition(String subject, String text) {
        return Proposition.stated(new ContextId("product:billing"), subject, text, KnowledgeType.PROCEDURAL, 1.0,
                0.8, 0, true, new SourceRef(new WorkId("w1"), 1), "human:human", Instant.EPOCH);
    }
}
