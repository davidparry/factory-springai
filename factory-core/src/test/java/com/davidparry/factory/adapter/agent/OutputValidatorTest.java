package com.davidparry.factory.adapter.agent;

import org.junit.jupiter.api.Test;
import org.springframework.ai.converter.BeanOutputConverter;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class OutputValidatorTest {

    private final OutputValidator validator = new OutputValidator(JsonFixtures.MAPPER,
            new BeanOutputConverter<>(Verdict.class).getJsonSchema());

    @Test
    void aValidReplyHasNoProblems() {
        assertThat(this.validator.problems("{\"status\":\"READY\",\"confidence\":0.9}")).isEmpty();
    }

    @Test
    void cleansTheReplyTheWayTheConverterDoesBeforeJudgingIt() {
        assertThat(this.validator.problems("```json\n{\"status\":\"READY\",\"confidence\":0.9}\n```")).isEmpty();
    }

    @Test
    void namesWhatIsWrongWithoutQuotingTheReply() {
        String problems = this.validator.problems("{\"status\":\"SECRET-REQ-TEXT\",\"confidence\":\"high\"}")
                .orElseThrow();

        assertThat(problems).isEqualTo("/confidence fails type").doesNotContain("SECRET", "high");
    }

    @Test
    void aMissingFieldIsNamedFromTheSchema() {
        assertThat(this.validator.problems("{\"status\":\"READY\"}")).contains(" is missing confidence");
    }

    @Test
    void aReplyThatIsNotJsonIsReportedAsSuch() {
        assertThat(this.validator.problems("Sure! The customer wants refunds.")).contains("the reply is not JSON");
        assertThat(this.validator.problems("  ")).contains("the reply was empty");
        assertThat(this.validator.problems(null)).contains("the reply was empty");
    }

    record Verdict(String status, double confidence) {
    }
}
