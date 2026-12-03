package com.davidparry.factory.cucumber;

import java.util.List;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** The tool calls a step must and may make, and the repair prompt a reply that broke its schema gets. */
public class GuardrailSteps {

    private static final String READ_THE_REQUIREMENTS = "{\"kind\":\"requirements\"}";

    @Autowired
    private WorkflowSteps workflow;

    @Autowired
    private CucumberSpringConfiguration.Scenarios scenarios;

    @Given("pack {string} must call the {string} tool at least once")
    public void packMustCallTheTool(String agent, String tool) {
        this.scenarios.require(agent, tool, 1);
    }

    @Given("the design model names the components {string} without calling a tool")
    public void theDesignModelAnswersWithoutATool(String name) {
        this.workflow.design().respondsWith(WorkflowSteps.draft(name));
    }

    @Given("the design model reads the board before it names the components {string}")
    public void theDesignModelReadsTheBoardFirst(String name) {
        this.workflow.design().respondsWithToolCall("boardLast", READ_THE_REQUIREMENTS);
        this.workflow.theDesignModelNamesTheComponents(name);
    }

    @Given("the design model reads the board {int} times")
    public void theDesignModelReadsTheBoard(int times) {
        for (int i = 0; i < times; i++) {
            this.workflow.design().respondsWithToolCall("boardLast", READ_THE_REQUIREMENTS);
        }
    }

    /** A try's first prompt is the step's own; its second is the repair Embabel sends after the reply failed. */
    @Then("every second design prompt tells the model {string}")
    public void everySecondDesignPromptTells(String text) {
        List<Prompt> prompts = this.workflow.design().recordedPrompts();
        assertThat(prompts).hasSizeGreaterThan(1);
        for (int i = 0; i < prompts.size(); i++) {
            if (i % 2 == 0) {
                assertThat(prompts.get(i).getContents()).as("prompt %d", i + 1).doesNotContain(text);
            }
            else {
                assertThat(prompts.get(i).getContents()).as("prompt %d", i + 1).contains(text);
            }
        }
    }
}
