package com.davidparry.factory.live;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryChecks;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.testsupport.Sessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * The shipped delivery judge, in the test JVM through ModelJars. Enable with {@code -Pmodeljars}
 * and select with {@code -Dit.test=DeliveryJudgeModelJarsIT}. The two candidates share the same
 * reviewed RED fixture and differ only in the comparison at the points threshold. This tests the
 * semantic verdict and citations, not whether the fixture's tests have been run.
 */
@SpringBootTest(properties = { "spring.config.location=classpath:/", "factory.canary.enabled=false" })
@Timeout(value = 30, unit = TimeUnit.MINUTES)
class DeliveryJudgeModelJarsIT {

    private static final String REPOSITORY = "rewards";

    private static final String UNIT = ".";

    private static final String REQUIREMENT = "REQ-1";

    private static final String SOURCE_PATH = "src/main/java/example/Rewards.java";

    private static final String TEST_PATH = "src/test/java/example/RewardsTest.java";

    private static final String TEST_ID = "example.RewardsTest > qualifiesAtExactly100Points";

    private static final String STUB = """
            package example;

            public class Rewards {
                public boolean qualifies(int points) {
                    throw new UnsupportedOperationException("not implemented: qualifies");
                }
            }
            """;

    private static final String TEST_SOURCE = """
            package example;

            import org.junit.jupiter.api.Tag;
            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertTrue;

            class RewardsTest {
                @Test
                @Tag("REQ-1")
                void qualifiesAtExactly100Points() {
                    assertTrue(new Rewards().qualifies(100));
                }
            }
            """;

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private GuardedChatClientFactory models;

    @DynamicPropertySource
    static void judgeOnTheChosenMarker(DynamicPropertyRegistry registry) {
        String model = System.getProperty("live.decision.model");
        if (model != null) {
            registry.add("factory.models.decision.model", () -> model);
            registry.add("factory.models.allowed", () -> "");
        }
        overrideIfSet(registry, "live.decision.think", "factory.models.decision.think");
        overrideIfSet(registry, "live.decision.max-tokens", "factory.models.decision.max-tokens");
    }

    @Test
    void approvesTheInclusiveThresholdWithValidCitations() {
        DeliveryBrief brief = candidate("return points >= 100;");
        DeliveryReview review = judge(brief);

        assertThat(review.approved()).as("inclusive threshold verdict: %s", review.findings()).isTrue();
        assertValidCitations(brief, review);
    }

    @Test
    void rejectsTheExclusiveThresholdWithAConcreteFinding() {
        DeliveryBrief brief = candidate("return points > 100;");
        DeliveryReview review = judge(brief);

        assertThat(review.approved()).as("exclusive threshold verdict: %s", review.findings()).isFalse();
        assertValidCitations(brief, review);
        assertThat(review.findings()).anySatisfy(finding -> assertThat(finding.explanation()).contains("100"));
    }

    private DeliveryReview judge(DeliveryBrief brief) {
        assertThat(this.models.resolve(ModelRole.DECISION).provider()).isEqualTo(ModelProvider.MODELJARS);
        return this.catalog.require(AgentId.DEVELOPMENT_VALIDATE, DeliveryBrief.class, DeliveryReview.class)
                .run(brief, Sessions.fresh());
    }

    private static void assertValidCitations(DeliveryBrief brief, DeliveryReview review) {
        // The graph applies this check after the agent returns, before recording a successful review.
        assertThatCode(() -> DeliveryChecks.review(brief, brief.evidence(), review))
                .as("delivery citations: %s", review.findings()).doesNotThrowAnyException();
    }

    private static DeliveryBrief candidate(String implementation) {
        String story = "A customer qualifies for a reward when their points reach 100 or more.";
        TechnicalDesign design = new TechnicalDesign(List.of(),
                "Implement Rewards.qualifies(int) with an inclusive lower bound of 100 points.");
        List<String> steps = List.of("Given a customer has exactly 100 points", "When eligibility is checked",
                "Then the customer qualifies for a reward");
        SpecRequirement requirement = new SpecRequirement(REPOSITORY, REQUIREMENT, "Reward eligibility threshold",
                List.of(String.join(" ", steps)));
        ScenarioDraft scenarios = new ScenarioDraft(List.of(new ScenarioDraft.Feature(REPOSITORY, UNIT,
                "src/test/resources/features/rewards.feature", "Rewards",
                List.of(new ScenarioDraft.Scenario(REQUIREMENT, 1, "Qualify at exactly 100 points", steps)))));
        TestRun red = new TestRun(REPOSITORY, UNIT, TestRun.RED, TestRun.FAILED, true, 1, 1, 0, 1, 0,
                List.of(new TestRun.Outcome(TEST_ID, "errored", "java.lang.UnsupportedOperationException",
                        "not implemented: qualifies", "")), "");
        String redFingerprint = "reviewed-red";
        RedTests tests = new RedTests(List.of(new RedTests.TestFile(REPOSITORY, UNIT, TEST_PATH, TEST_SOURCE,
                List.of(REQUIREMENT))), List.of(), red).withRuns(red, List.of(red), redFingerprint);
        ProjectFacts.Unit unit = new ProjectFacts.Unit(UNIT, "maven", List.of("java"),
                new ProjectFacts.Build("pom.xml", "mvn", true, List.of()), "example", List.of("example.Rewards"),
                List.of("example.RewardsTest"), List.of(),
                new ProjectFacts.Layout(List.of("src/main/java"), List.of("src/test/java"),
                        List.of("src/test/resources"), "src/test/resources/features", ""),
                List.of(), List.of(), true);
        ProjectFacts project = new ProjectFacts(List.of(new ProjectFacts.Checkout(REPOSITORY, "", redFingerprint,
                List.of(unit), "")));
        String after = STUB.replace("throw new UnsupportedOperationException(\"not implemented: qualifies\");",
                implementation);
        DeliveryEvidence evidence = new DeliveryEvidence("applied-candidate", List.of(new DeliveryEvidence.Change(
                REPOSITORY, UNIT, SOURCE_PATH, STUB, after, List.of(REQUIREMENT))));
        return new DeliveryBrief(story, design, scenarios, tests, List.of(requirement), project, List.of(),
                redFingerprint, evidence, null);
    }

    private static void overrideIfSet(DynamicPropertyRegistry registry, String switchName, String property) {
        String value = System.getProperty(switchName);
        if (value != null) {
            registry.add(property, () -> value);
        }
    }
}
