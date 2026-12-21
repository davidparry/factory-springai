package com.davidparry.factory.cucumber;

import java.util.List;
import java.util.Map;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedCheckout;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The design review between the task plan and the technical design, on a checkout where this run
 * wrote a requirement, so the review asks its model. One model answers the design role in the order
 * it is asked, so each round's replies, the review's among them, are queued in that order.
 */
public class DesignReviewSteps {

    private static final String REPOSITORY = "petstore";

    private static final String COMPONENTS = "You extract the components implied by a requirements document.";

    private static final String TASK_PLAN = "List the tasks the requirements call for.";

    private static final String TECHNICAL = "Copy the application from the survey";

    private static final String REPLANNED = "{\"tasks\":[{\"id\":\"t1\",\"requirementId\":\"AC-1\","
            + "\"summary\":\"make X happen when it runs\"}]}";

    private static final DesignReview.Finding DUPLICATE = new DesignReview.Finding(DesignReview.COMPONENT, "billing",
            "AC-1", "duplicates-existing", "The petstore already bills each order in its checkout.",
            "Charge on the checkout the petstore has, and drop the billing component.");

    private static final DesignReview.Finding UNTIED = new DesignReview.Finding(DesignReview.TASK, "t1", "AC-1",
            "not-tied", "Doing the work is not what AC-1 asks for.", "Say that the task makes X happen when it runs.");

    @Autowired
    private WorkflowSteps workflow;

    @Autowired
    private ScriptedCheckout checkout;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

    @Autowired
    private JsonMapper json;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    @Given("this run wrote {string} in the petstore checkout")
    public void thisRunWrote(String requirement) {
        this.checkout.wrote(List.of(new SpecRequirement(REPOSITORY, requirement, "Do X",
                List.of("Given X is asked for, when it runs, then X happens"))));
    }

    @Given("the design review finds a component the product already has, then approves the components drawn again")
    public void theDesignReviewFindsADuplicateComponent() {
        this.workflow.queueDesignRounds(() -> {
            firstRound(DUPLICATE);
            this.design.respondsWith(WorkflowSteps.componentDraft("Ledger"));
            this.design.respondsWith(WorkflowSteps.TASKS);
            this.judge.respondsWith(WorkflowSteps.TRACE);
            this.design.respondsWith(WorkflowSteps.DESIGN_APPROVED);
            this.design.respondsWith(WorkflowSteps.TECHNICAL);
        });
    }

    @Given("the design review finds a task that is not tied to its criterion, then approves the new plan")
    public void theDesignReviewFindsAnUntiedTask() {
        this.workflow.queueDesignRounds(() -> {
            firstRound(UNTIED);
            this.design.respondsWith(REPLANNED);
            this.judge.respondsWith(WorkflowSteps.TRACE);
            this.design.respondsWith(WorkflowSteps.DESIGN_APPROVED);
            this.design.respondsWith(WorkflowSteps.TECHNICAL);
        });
    }

    @Given("the design review finds a task that is not tied to its criterion in every round")
    public void theDesignReviewFindsAnUntiedTaskInEveryRound() {
        this.workflow.queueDesignRounds(() -> {
            firstRound(UNTIED);
            this.design.respondsWith(REPLANNED);
            this.judge.respondsWith(WorkflowSteps.TRACE);
            this.design.respondsWith(revise(UNTIED));
            this.design.respondsWith(WorkflowSteps.TECHNICAL);
        });
    }

    @Then("the design review approved round {int}")
    public void theDesignReviewApproved(int round) {
        RunBoard board = new RunBoard(this.memory, this.codec, this.workflow.work());
        assertThat(board.succeeded(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, round))).hasValueSatisfying(
                review -> assertThat(board.output(review, DesignReview.class).approved()).isTrue());
    }

    @Then("the second components prompt holds the earlier draft and what the review found")
    public void theSecondComponentsPromptHoldsTheFinding() {
        List<String> asked = asked(COMPONENTS);
        assertThat(asked).hasSize(2);
        assertThat(asked.getFirst()).doesNotContain("Your earlier draft").doesNotContain("Notes:");
        assertThat(asked.getLast())
                .contains("Your earlier draft (id | name | responsibility | requirement ids):\n"
                        + "- billing | Billing | Billing | AC-1\n")
                .contains("Notes:\n- The design review of round 1 found " + DUPLICATE.note() + "\n");
    }

    @Then("the second task plan prompt holds the earlier plan and what the review found")
    public void theSecondTaskPlanPromptHoldsTheFinding() {
        List<String> asked = asked(TASK_PLAN);
        assertThat(asked).hasSize(2);
        assertThat(asked.getFirst()).doesNotContain("Your earlier plan").doesNotContain("Notes:");
        assertThat(asked.getLast())
                .contains("Component draft (id | name | requirement ids):\n- billing | Billing | AC-1\n")
                .contains("Your earlier plan (id | requirement id | summary):\n- t1 | AC-1 | do the work\n")
                .contains("Notes:\n- The design review of round 1 found " + UNTIED.note() + "\n");
    }

    @Then("the technical design was told what the review of round 1 found, which round 2 changed")
    public void theTechnicalDesignWasToldWhatRoundTwoChanged() {
        assertThat(asked(TECHNICAL)).singleElement().asString()
                .contains("- The design review of round 1 found " + DUPLICATE.note()
                        + " Round 2 changed the design for it.");
        assertThat(this.checkout.reviews()).containsExactly(List.of("Design round 1: " + DUPLICATE.note()));
    }

    @Then("the technical design was told what each round found, the last of which a person let stand")
    public void theTechnicalDesignWasToldWhatEachRoundFound() {
        assertThat(asked(TECHNICAL)).singleElement().asString()
                .contains("- The design review of round 1 found " + UNTIED.note()
                        + " Round 2 changed the design for it.")
                .contains("- The design review of round 2 found " + UNTIED.note() + " A person let it stand.");
        assertThat(this.checkout.reviews()).containsExactly(List.of("Design round 1: " + UNTIED.note(),
                "Design round 2, let stand by a person: " + UNTIED.note()));
    }

    /** The first round's replies: the draft, the risks, the plan and the trace, then a review finding {@code finding}. */
    private void firstRound(DesignReview.Finding finding) {
        this.design.respondsWith(WorkflowSteps.componentDraft("Billing"));
        this.design.respondsWith(WorkflowSteps.RISKS);
        this.design.respondsWith(WorkflowSteps.TASKS);
        this.judge.respondsWith(WorkflowSteps.TRACE);
        this.design.respondsWith(revise(finding));
    }

    private String revise(DesignReview.Finding finding) {
        return this.json.writeValueAsString(Map.of("verdict", DesignReview.REVISE, "findings", List.of(Map.of(
                "target", finding.target(), "ref", finding.ref(), "requirementId", finding.requirementId(),
                "kind", finding.kind(), "problem", finding.problem(), "change", finding.change()))));
    }

    /** The user message of each prompt the design model got whose system prompt holds {@code system}, oldest first. */
    private List<String> asked(String system) {
        return this.design.recordedPrompts().stream()
                .filter(prompt -> prompt.getSystemMessage().getText().contains(system))
                .map(prompt -> prompt.getUserMessage().getText())
                .toList();
    }
}
