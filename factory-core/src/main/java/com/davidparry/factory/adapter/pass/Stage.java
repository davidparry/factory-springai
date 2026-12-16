package com.davidparry.factory.adapter.pass;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.embabel.agent.api.annotation.AchievesGoal;
import com.embabel.agent.api.annotation.Action;
import com.embabel.agent.api.annotation.Provided;
import com.embabel.agent.api.annotation.State;
import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.core.hitl.AwaitableResponseException;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Where a run's pass stands, as Embabel's state machine holds it: each stage's action returns the
 * next stage, and Embabel hides the stage it leaves. A run screens the text sent to it, has the
 * readiness agent judge it, waits for answers while the verdict asks for them, runs the design
 * steps in order, and ends in one of the four goals. Judging and designing are the
 * {@link FactoryPass} agent's actions on their stage, which gives them the run's retry.
 *
 * <p>The blackboard hides a value by equality, so each stage carries a {@code visit} id of its own:
 * a stage the run comes back to is a new value, never one already hidden. A stage holding another,
 * as a wait holds where each decision sends the run, names its type in the snapshot so it restores.
 */
@State
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "stage")
@JsonSubTypes({ @JsonSubTypes.Type(value = Stage.Screening.class, name = "screening"),
        @JsonSubTypes.Type(value = Stage.Judging.class, name = "judging"),
        @JsonSubTypes.Type(value = Stage.AwaitingAnswers.class, name = "awaiting-answers"),
        @JsonSubTypes.Type(value = Stage.Designing.class, name = "designing"),
        @JsonSubTypes.Type(value = Stage.AwaitingPerson.class, name = "awaiting-person"),
        @JsonSubTypes.Type(value = Stage.Done.class, name = "done"),
        @JsonSubTypes.Type(value = Stage.Escalated.class, name = "escalated"),
        @JsonSubTypes.Type(value = Stage.Failed.class, name = "failed"),
        @JsonSubTypes.Type(value = Stage.Stopped.class, name = "stopped") })
public sealed interface Stage {

    /** This stage again, as a value the blackboard has not hidden. */
    Stage again();

    private static String fresh(String visit) {
        return visit == null || visit.isBlank() ? UUID.randomUUID().toString() : visit;
    }

    /**
     * The screen reads the requirements, every answer and every decision note before an agent does,
     * then the run goes on to {@code then}, or to judging round {@code round} when it is null.
     */
    record Screening(int round, Stage then, String visit) implements Stage {

        public Screening {
            visit = Stage.fresh(visit);
        }

        public Screening(int round) {
            this(round, null, null);
        }

        public Screening(int round, Stage then) {
            this(round, then, null);
        }

        @Action(canRerun = true, description = "Screen the requirements, answers and notes")
        public Stage screen(RequirementsDocument requirements, OperationContext context, @Provided PassSteps steps) {
            return steps.screen(this, context);
        }

        @Override
        public Stage again() {
            return new Screening(this.round, this.then);
        }
    }

    /** The readiness agent judges the requirements in clarification round {@code round}. */
    record Judging(int round, String visit) implements Stage {

        public Judging {
            visit = Stage.fresh(visit);
        }

        public Judging(int round) {
            this(round, null);
        }

        @Override
        public Stage again() {
            return new Judging(this.round);
        }
    }

    /** The run waits for answers to the questions of round {@code round}'s verdict. */
    record AwaitingAnswers(int round, List<String> questions, String visit) implements Stage {

        public AwaitingAnswers {
            questions = questions == null ? List.of() : List.copyOf(questions);
            visit = Stage.fresh(visit);
        }

        public AwaitingAnswers(int round, List<String> questions) {
            this(round, questions, null);
        }

        @Action(canRerun = true, description = "Wait for answers to the readiness questions")
        public Stage await() {
            throw new AwaitableResponseException(new QuestionsRequest(this.round, this.questions));
        }

        @Override
        public Stage again() {
            return new AwaitingAnswers(this.round, this.questions);
        }
    }

    /** Design step {@code agent} runs: the component draft, the risks, the task plan or the report. */
    record Designing(String agent, String visit) implements Stage {

        public Designing {
            Objects.requireNonNull(agent, "agent");
            visit = Stage.fresh(visit);
        }

        public Designing(AgentId agent) {
            this(agent.value(), null);
        }

        @Override
        public Stage again() {
            return new Designing(this.agent, null);
        }
    }

    /**
     * The run waits for a person's decision on request {@code request}: a review of a step's output or
     * a decision on a step that kept failing. {@code rerun} is where a {@code proceed} or a
     * {@code needs-info} sends it, and {@code approved} where an {@code approve} does.
     */
    record AwaitingPerson(String request, Stage rerun, Stage approved, String visit) implements Stage {

        public AwaitingPerson {
            Objects.requireNonNull(request, "request");
            Objects.requireNonNull(rerun, "rerun");
            Objects.requireNonNull(approved, "approved");
            visit = Stage.fresh(visit);
        }

        public AwaitingPerson(String request, Stage rerun, Stage approved) {
            this(request, rerun, approved, null);
        }

        @Action(canRerun = true, description = "Wait for a person's decision")
        public Stage await() {
            throw new AwaitableResponseException(new PersonRequest(this.request));
        }

        @Override
        public Stage again() {
            return new AwaitingPerson(this.request, this.rerun.again(), this.approved.again());
        }
    }

    /** The design is complete and traced. */
    record Done(String visit) implements Stage {

        public Done {
            visit = Stage.fresh(visit);
        }

        public Done() {
            this(null);
        }

        @AchievesGoal(description = "The requirements are designed, planned, traced, and technically designed against the application")
        @Action(description = "Complete the run")
        public Outcome complete() {
            return new Outcome(RunStatus.COMPLETED, "");
        }

        @Override
        public Stage again() {
            return new Done();
        }
    }

    /** The run cannot get further alone, for {@code reason}. */
    record Escalated(String reason, String visit) implements Stage {

        public Escalated {
            Objects.requireNonNull(reason, "reason");
            visit = Stage.fresh(visit);
        }

        public Escalated(String reason) {
            this(reason, null);
        }

        @AchievesGoal(description = "The run needs a person to step in")
        @Action(description = "Escalate the run")
        public Outcome escalate() {
            return new Outcome(RunStatus.ESCALATED, this.reason);
        }

        @Override
        public Stage again() {
            return new Escalated(this.reason);
        }
    }

    /** A step hit a failure retrying cannot fix, or a person rejected its output. */
    record Failed(String reason, String visit) implements Stage {

        public Failed {
            Objects.requireNonNull(reason, "reason");
            visit = Stage.fresh(visit);
        }

        public Failed(String reason) {
            this(reason, null);
        }

        @AchievesGoal(description = "The run failed")
        @Action(description = "Fail the run")
        public Outcome fail() {
            return new Outcome(RunStatus.FAILED, this.reason);
        }

        @Override
        public Stage again() {
            return new Failed(this.reason);
        }
    }

    /** The kill switch or the run's deadline stopped it before its next step. */
    record Stopped(String reason, String visit) implements Stage {

        public Stopped {
            Objects.requireNonNull(reason, "reason");
            visit = Stage.fresh(visit);
        }

        public Stopped(String reason) {
            this(reason, null);
        }

        @AchievesGoal(description = "The run was stopped")
        @Action(description = "Stop the run")
        public Outcome stop() {
            return new Outcome(RunStatus.TERMINATED, this.reason);
        }

        @Override
        public Stage again() {
            return new Stopped(this.reason);
        }
    }
}
