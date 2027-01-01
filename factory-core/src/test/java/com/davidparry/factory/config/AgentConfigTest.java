package com.davidparry.factory.config;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.assurance.OptionBrief;
import com.davidparry.factory.domain.assurance.OptionScore;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityBrief;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestRun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentConfigTest {

    @Test
    void aDeliveryReviewIsCheckedOnlyWhenTheBriefHasEvidence() {
        var check = new AgentConfig().developmentValidateBinding().options().evidenceCheck();
        var review = new DeliveryReview(true, List.of());
        var bare = brief(null);

        assertThatCode(() -> check.accept(bare, review)).doesNotThrowAnyException();

        var evidence = new DeliveryEvidence("candidate-1", List.of(
                new DeliveryEvidence.Change("shop", "core", "src/A.java", null, "class A {}", List.of("REQ-1"))));
        assertThatThrownBy(() -> check.accept(brief(evidence), review)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void theSecurityAndSelectionAgentsLeaveTheRecordToTheFactory() {
        AgentConfig config = new AgentConfig();

        assertThat(config.securityReviewBinding().options().factoryRecords()).isTrue();
        assertThat(config.architectureSelectBinding().options().factoryRecords()).isTrue();
    }

    @Test
    void theReviewersMustScoreEveryComparedOption() {
        AgentConfig config = new AgentConfig();
        String compared = "Option primary (id | name | responsibility | requirement ids):\n"
                + "Option alt-split (id | name | responsibility | requirement ids):\n";
        var select = config.architectureSelectBinding().options().evidenceCheck();
        var scored = new OptionScores(List.of(new OptionScore("primary", 80, ""), new OptionScore("alt-split", 70, "")));
        assertThatCode(() -> select.accept(new OptionBrief(compared), scored)).doesNotThrowAnyException();
        assertThatThrownBy(() -> select.accept(new OptionBrief(compared),
                new OptionScores(List.of(new OptionScore("primary", 80, "")))))
                .isInstanceOf(IllegalArgumentException.class);

        var security = config.securityReviewBinding().options().evidenceCheck();
        var review = new SecurityReview("s", 0.9, List.of(), List.of(), scored.scores());
        var alternatives = new SecurityBrief(SecurityReport.ALTERNATIVES, "", List.of(), List.of(), compared);
        assertThatCode(() -> security.accept(alternatives, review)).doesNotThrowAnyException();
        var baseline = new SecurityBrief(SecurityReport.BASELINE, "", List.of(), List.of(), compared);
        assertThatCode(() -> security.accept(baseline, new SecurityReview("s", 0.9, List.of(), List.of(), List.of())))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> security.accept(alternatives,
                new SecurityReview("s", 0.9, List.of(), List.of(), List.of())))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static DeliveryBrief brief(DeliveryEvidence evidence) {
        var red = new TestRun("shop", "core", TestRun.RED, TestRun.FAILED, true, 1, 1, 1, 0, 0, List.of(), "");
        return new DeliveryBrief("story", new TechnicalDesign(List.of(), ""), new ScenarioDraft(List.of()),
                new RedTests(List.of(), List.of(), List.of(), red, List.of(red), "red"), List.of(),
                new ProjectFacts(List.of()), List.of(), "red", evidence, null);
    }
}
