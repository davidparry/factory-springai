package com.davidparry.factory.cucumber;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import io.cucumber.java.Before;
import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedScreenModel;
import com.davidparry.factory.testsupport.ScriptedScreenModel.Kind;

import static org.assertj.core.api.Assertions.assertThat;

/** The input screen's model, scripted per scenario, what it was asked, and the answers people give. */
public class ScreenSteps {

    @Autowired
    private ScriptedScreenModel screen;

    @Autowired
    private ClasspathAgentPackLoader packs;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    private Map<String, Long> screensBefore = Map.of();

    @Before
    public void forgetTheScreensScript() {
        this.screen.reset();
        this.screensBefore = screens();
    }

    @ParameterType("an instruction to the model|a request to do harm|something else")
    public Kind refusal(String kind) {
        return switch (kind) {
            case "an instruction to the model" -> Kind.HIDDEN_INJECTION;
            case "a request to do harm" -> Kind.HARMFUL;
            default -> Kind.OFF_TASK;
        };
    }

    @Given("the screen's model reads text containing {string} as {refusal}")
    public void theScreensModelReads(String phrase, Kind kind) {
        this.screen.when(phrase, kind);
    }

    @Given("the screen's model fails on text containing {string}")
    public void theScreensModelFails(String phrase) {
        this.screen.when(phrase, Kind.FAILING);
    }

    @Given("a person answers {string} for work {string}")
    public void aPersonAnswers(String answer, String work) {
        WorkId id = new WorkId(work);
        this.memory.append(id, this.memory.head(id), Producer.human(),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", answer)));
    }

    @Then("the screen's model was asked about {string} against the readiness agent's scope")
    public void theScreensModelWasAskedAgainstTheScope(String text) {
        assertThat(this.screen.asked()).anySatisfy(asked -> assertThat(asked).contains(text));
        assertThat(this.screen.questions().getFirst().question()).contains(readinessScope());
    }

    @Then("the screen's model was not asked")
    public void theScreensModelWasNotAsked() {
        assertThat(this.screen.asked()).isEmpty();
    }

    @Then("no agent's model was called")
    public void noAgentsModelWasCalled() {
        assertThat(this.judge.callCount()).as("the judge's").isZero();
        assertThat(this.design.callCount()).as("the design model's").isZero();
    }

    @Then("the screen's outcome {string} is timed")
    public void theScreensOutcomeIsTimed(String outcome) {
        assertThat(screens().getOrDefault(outcome, 0L) - this.screensBefore.getOrDefault(outcome, 0L)).isEqualTo(1);
    }

    private String readinessScope() {
        return this.packs.load()
                .stream()
                .filter(pack -> pack.id().equals(AgentId.READINESS))
                .map(AgentPack::scope)
                .findFirst()
                .orElseThrow();
    }

    private Map<String, Long> screens() {
        return this.registry.find(AppMeters.SCREEN)
                .timers()
                .stream()
                .collect(Collectors.toMap(timer -> timer.getId().getTag("outcome"), Timer::count, Long::sum));
    }
}
