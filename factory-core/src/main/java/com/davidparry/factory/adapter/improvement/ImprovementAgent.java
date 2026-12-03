package com.davidparry.factory.adapter.improvement;

import java.util.Map;

import com.embabel.agent.api.annotation.AchievesGoal;
import com.embabel.agent.api.annotation.Action;
import com.embabel.agent.api.annotation.Agent;
import com.embabel.agent.api.annotation.Provided;
import com.embabel.agent.api.common.ActionContext;
import com.embabel.agent.api.common.workflow.loop.AttemptHistory;
import com.embabel.agent.api.common.workflow.loop.RepeatUntilAcceptableBuilder;
import com.embabel.common.ai.model.LlmOptions;

import com.davidparry.factory.adapter.improvement.ImprovementSteps.Checked;
import com.davidparry.factory.adapter.improvement.ImprovementSteps.Draft;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;

/**
 * The improvement loop, as one Embabel agent: it triages a stopped pass, then drafts and reviews one
 * allowlisted change in an Embabel {@code RepeatUntilAcceptable} loop of at most two drafts. Each
 * step runs on its pack's role, with its {@code prompts/<id>.jinja} template and a typed reply. It
 * is not a factory run, so the replay does not record it.
 */
@Agent(name = ImprovementAgent.NAME, description = "Triage a stopped factory pass, then draft and review one change")
public class ImprovementAgent {

    public static final String NAME = "factory-improvement";

    static final int DRAFTS = 2;

    @AchievesGoal(description = "The stopped pass is judged")
    @Action(description = "Triage the pass, then draft and review a change for the agent that failed")
    public Decision judge(ImprovementCase input, ActionContext context, @Provided ImprovementSteps steps) {
        ImprovementSteps.Model model = new ImprovementSteps.Model() {

            @Override
            public <T> T ask(AgentId agent, Class<T> type, String message) {
                return context.ai()
                        .withLlm(LlmOptions.withLlmForRole(agent.value()))
                        .withId(agent.value())
                        .rendering(agent.value())
                        .createObject(type, Map.of("message", message));
            }
        };
        return steps.judge(input, model, (draft, check) -> RepeatUntilAcceptableBuilder.returning(Draft.class)
                .consuming(ImprovementCase.class)
                .withFeedbackClass(Checked.class)
                .withMaxIterations(DRAFTS)
                .withScoreThreshold(1.0)
                .repeating(attempt -> {
                    AttemptHistory<ImprovementCase, Draft, Checked> history = attempt.getAttemptHistory();
                    Checked last = history.lastFeedback();
                    // Once a draft is acceptable or the drafts have run out, Embabel's planner can pick this
                    // step again, as cheap as consolidating; it hands back the best draft then, unasked.
                    if (last != null && (last.accepted() || history.attemptCount() >= DRAFTS)) {
                        return history.bestSoFar().getResult();
                    }
                    return draft.apply(last == null ? null : last.rejection());
                })
                .withEvaluator(evaluation -> check.apply(evaluation.getResultToEvaluate()))
                .asSubProcess(context));
    }
}
