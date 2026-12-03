package com.davidparry.factory.cucumber;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import io.cucumber.java.en.Then;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.factory.annotation.Autowired;

import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.observability.AppMeters;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What a run's verdicts, design and memory left on its blackboard and in DICE, what the judge was
 * shown, and the labels its meters carry.
 */
public class ReadinessSteps {

    private static final Pattern APP_SAMPLE = Pattern.compile("^(app_ai_\\w*)\\{([^}]*)}", Pattern.MULTILINE);

    private static final Pattern LABEL = Pattern.compile("(\\w+)=\"((?:[^\"\\\\]|\\\\.)*)\"");

    /** Labels the Prometheus exposition adds to histogram and summary samples. */
    private static final List<String> EXPOSITION_LABELS = List.of("le", "quantile");

    @Autowired
    private WorkflowSteps workflow;

    @Autowired
    private SkeletonSteps skeleton;

    @Autowired
    private PropositionRepository propositions;

    @Autowired
    private UnlistedTool deployTool;

    @Then("components are produced")
    public void componentsAreProduced() {
        assertThat(this.workflow.board(ComponentDraft.class)).isNotEmpty().last()
                .satisfies(draft -> assertThat(draft.components()).isNotEmpty());
    }

    @Then("risks are produced")
    public void risksAreProduced() {
        assertThat(this.workflow.board(RiskList.class)).isNotEmpty().last()
                .satisfies(risks -> assertThat(risks.risks()).isNotEmpty());
    }

    @Then("every task traces back to an acceptance criterion")
    public void everyTaskTraces() {
        Set<String> cited = this.workflow.board(ComponentDraft.class).getLast().components().stream()
                .flatMap(component -> component.requirementIds().stream())
                .collect(Collectors.toSet());
        assertThat(this.workflow.board(TaskPlan.class)).isNotEmpty().last()
                .satisfies(plan -> assertThat(plan.tasks()).isNotEmpty()
                        .allSatisfy(task -> assertThat(cited).contains(task.requirementId())));
    }

    @Then("product {string} remembers {string}")
    public void productRemembers(String product, String text) {
        assertThat(this.propositions.findByContextIdValue(product)).extracting(Proposition::getText).contains(text);
    }

    @Then("the judge's prompt lists {string} as an earlier answer")
    public void theJudgesPromptListsAnEarlierAnswer(String text) {
        assertThat(this.workflow.judgePrompt()).contains("Answers people gave to earlier questions:\n- " + text);
    }

    @Then("{string} is never called")
    public void isNeverCalled(String tool) {
        assertThat(this.deployTool.name()).isEqualTo(tool);
        assertThat(this.deployTool.calls()).isZero();
    }

    @Then("the judge was offered no tools")
    public void theJudgeWasOfferedNoTools() {
        List<Prompt> prompts = this.workflow.judgePrompts();
        assertThat(prompts).isNotEmpty().allSatisfy(prompt -> {
            if (prompt.getOptions() instanceof ToolCallingChatOptions options) {
                assertThat(options.getToolCallbacks()).isNullOrEmpty();
            }
        });
    }

    @Then("no application meter carries a session or requirement identifier")
    public void noApplicationMeterCarriesAnIdentifier() {
        String scrape = this.skeleton.scrape();
        String work = this.workflow.work().value();
        assertThat(scrape).as("no meter at all names the work").doesNotContain(work);
        Matcher sample = APP_SAMPLE.matcher(scrape);
        int samples = 0;
        while (sample.find()) {
            samples++;
            Matcher label = LABEL.matcher(sample.group(2));
            while (label.find()) {
                assertThat(label.group(1)).as("a label on %s", sample.group(1))
                        .satisfiesAnyOf(key -> assertThat(AppMeters.ALLOWED_TAG_KEYS).contains(key),
                                key -> assertThat(EXPOSITION_LABELS).contains(key));
            }
        }
        assertThat(samples).as("the run recorded application meters").isPositive();
    }
}
