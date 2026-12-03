package com.davidparry.factory.adapter.pass;

import com.embabel.agent.api.annotation.Action;
import com.embabel.agent.api.annotation.Agent;
import com.embabel.agent.api.annotation.Provided;
import com.embabel.agent.api.common.OperationContext;

import com.davidparry.factory.domain.readiness.RequirementsDocument;

/**
 * The factory's run, as one Embabel agent: a run starts at the screen, and its {@link Stage}s take
 * it from there to one of four goals. Embabel's planner picks each next action from the stage on the
 * blackboard, its budget and early-termination policies stop a run that runs too long, and its
 * process repository keeps the run while it waits for people.
 *
 * <p>The two steps that ask a model, judging and designing, are this agent's actions on their stage
 * rather than the stage's own, because Embabel gives an agent's action the retry its
 * {@code actionRetryPolicyExpression} names and a {@code @State} action only its default one.
 */
@Agent(name = FactoryPass.NAME, description = "Judge requirements, ask people what is missing, then design, plan and trace them")
public class FactoryPass {

    public static final String NAME = "factory-pass";

    /** Where a step's tries are configured: {@code max-attempts} and its backoff. */
    public static final String RETRY = "factory.runs.retry";

    @Action(description = "Start the run at the screen")
    public Stage begin(RequirementsDocument requirements) {
        return new Stage.Screening(1);
    }

    @Action(canRerun = true, description = "Judge whether design can start", actionRetryPolicyExpression = RETRY)
    public Stage judge(Stage.Judging judging, RequirementsDocument requirements, OperationContext context,
            @Provided PassSteps steps) {
        return steps.judge(judging, context);
    }

    @Action(canRerun = true, description = "Run the next design step", actionRetryPolicyExpression = RETRY)
    public Stage design(Stage.Designing designing, RequirementsDocument requirements, OperationContext context,
            @Provided PassSteps steps) {
        return steps.design(designing, context);
    }
}
