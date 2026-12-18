package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.converter.BeanOutputConverter;

import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.RedTests;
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
    void theUnitStepMayLeaveOutItsRunAndTheMethodsItAddsToTypesThatExist() {
        String schema = new BeanOutputConverter<>(RedTests.class).getJsonSchema();
        OutputValidator unit = new OutputValidator(JsonFixtures.MAPPER, schema);

        assertThat(JsonFixtures.MAPPER.readTree(schema).path("required").toString()).isEqualTo("[\"files\",\"stubs\"]");
        assertThat(unit.problems("{\"files\":[],\"stubs\":[]}")).isEmpty();
        assertThat(unit.problems("{\"files\":[],\"stubs\":[],\"members\":[{\"repository\":\"\",\"unit\":\".\","
                + "\"type\":\"com.shop.Cart\",\"imports\":[],\"methods\":[{\"name\":\"count\",\"returns\":\"int\","
                + "\"parameters\":[],\"isStatic\":false}]}]}")).isEmpty();
    }

    @Test
    void theReviewMayLeaveOutWhetherItIsFinalAndAFindingItsHome() {
        BeanOutputConverter<ArchitectureReview> converter = new BeanOutputConverter<>(ArchitectureReview.class);
        String schema = converter.getJsonSchema();
        OutputValidator review = new OutputValidator(JsonFixtures.MAPPER, schema);
        String finding = "{\"target\":\"stub\",\"ref\":\"com.shop.Checkout\",\"requirementId\":\"REQ-1\","
                + "\"kind\":\"wrong-place\",\"problem\":\"p\",\"change\":\"c\"}";

        assertThat(JsonFixtures.MAPPER.readTree(schema).path("required").toString())
            .isEqualTo("[\"findings\",\"verdict\"]");
        assertThat(review.problems("{\"verdict\":\"revise\",\"findings\":[" + finding + "]}")).isEmpty();
        assertThat(converter.convert("{\"verdict\":\"revise\",\"findings\":[" + finding + "]}"))
            .isEqualTo(new ArchitectureReview("revise", List.of(new ArchitectureReview.Finding("stub", "com.shop.Checkout",
                    "REQ-1", "wrong-place", "p", "c", "")), false));
        assertThat(converter.convert("{\"verdict\":\"approved\",\"findings\":[],\"final\":true}").last()).isTrue();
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
