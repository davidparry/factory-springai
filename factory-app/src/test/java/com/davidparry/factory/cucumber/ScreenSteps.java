package com.davidparry.factory.cucumber;

import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import com.embabel.common.ai.decision.Question;

import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.adapter.pass.ScreenOverride;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedScreen;

import static org.assertj.core.api.Assertions.assertThat;

/** The input screen's decision service, scripted per scenario, what it was asked, and a reviewer's allowance. */
public class ScreenSteps {

    @Autowired
    private CucumberSpringConfiguration.Scenarios scenarios;

    @Autowired
    private WorkflowSteps workflow;

    @Autowired
    private AgentPacks packs;

    @Autowired
    private ScreenOverride override;

    @ParameterType("an instruction to the model|a request to do harm|something else")
    public ScriptedScreen.Reading refusal(String kind) {
        return switch (kind) {
            case "an instruction to the model" -> ScriptedScreen.Reading.INSTRUCTION;
            case "a request to do harm" -> ScriptedScreen.Reading.HARM;
            default -> ScriptedScreen.Reading.OTHER;
        };
    }

    @Given("the screen's model reads text containing {string} as {refusal}")
    public void theScreensModelReads(String phrase, ScriptedScreen.Reading reading) {
        this.scenarios.screen.reads(phrase, reading);
    }

    @Given("the screen's model fails on text containing {string}")
    public void theScreensModelFails(String phrase) {
        this.scenarios.screen.reads(phrase, ScriptedScreen.Reading.FAILURE);
    }

    @When("a reviewer allows the refused text of work {string}")
    public void aReviewerAllowsTheRefusedText(String work) {
        this.override.allow(new WorkId(work), "reviewer");
    }

    @Then("the screen's model was asked about {string} against the readiness agent's scope")
    public void theScreensModelWasAskedAgainstTheScope(String text) {
        String scope = this.packs.pack(AgentId.READINESS).scope();
        assertThat(this.scenarios.screen.asked()).anySatisfy(asked -> {
            assertThat(asked.getInput()).contains(text);
            assertThat(asked.getSpec().getQuestions()).extracting(Question::getInstructions)
                    .anySatisfy(question -> assertThat(question).contains(scope));
        });
    }

    @Then("the screen's outcome {string} is timed")
    public void theScreensOutcomeIsTimed(String outcome) {
        theScreensOutcomeIsTimed(outcome, 1);
    }

    @Then("the screen's outcome {string} is timed {int} times")
    public void theScreensOutcomeIsTimed(String outcome, int times) {
        assertThat(this.workflow.counted(AppMeters.SCREEN, "outcome", outcome)).isEqualTo(times);
    }
}
