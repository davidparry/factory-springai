package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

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
    void aQuestionWithNothingAfterItsAnswerMarkIsUnanswered() {
        assertThat(Questions.unanswered("Q: Which region?")).isTrue();
        assertThat(Questions.unanswered("  Q: Which region? A:   ")).isTrue();
        assertThat(Questions.unanswered("Q: Which region? A: eu-west-1")).isFalse();
        assertThat(Questions.unanswered("eu-west-1")).as("free text answers something").isFalse();
        assertThat(Questions.unanswered("A: only an answer")).isFalse();
    }

    @Test
    void theQuestionComesFromTheSubjectWhenThatIsOne() {
        assertThat(Questions.of("qa:which region", "Q: Where? A: eu")).isEqualTo("which region");
        assertThat(Questions.of("work:REQ-1", "Q: Where? A: eu")).isEqualTo("Where?");
        assertThat(Questions.of("qa:", "Q: Where? A: eu")).isEqualTo("Where?");
    }

    @Test
    void shortWordsAreLeftOutUnlessNothingElseIsLeft() {
        assertThat(Questions.wordsOf("is the retention period set"))
                .containsExactlyInAnyOrder("the", "retention", "period", "set");
        assertThat(Questions.wordsOf("Is it")).containsExactly("is it");
    }
}
