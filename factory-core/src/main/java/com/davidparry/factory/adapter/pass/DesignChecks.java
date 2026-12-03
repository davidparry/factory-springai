package com.davidparry.factory.adapter.pass;

import java.util.Optional;
import java.util.function.Function;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.Blackboard;

import com.davidparry.factory.domain.design.CitesRequirements;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.CoversDraft;
import com.davidparry.factory.domain.design.DesignGuard;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TaskPlanGuard;
import com.davidparry.factory.domain.design.TraceabilityGuard;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.design.TracesToDraft;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

/**
 * The validators of the design outputs' constraints, which check an output against what the run
 * holds: the requirements, the component draft and the task plan on the blackboard of the process
 * the output was made for. Embabel validates a model's answer before it hands it over, tells the
 * model what was wrong and asks once more, so a design guard's reason reaches the model the way a
 * schema error does. Outside a run there is nothing to check against, and every output passes.
 *
 * <p>Hibernate Validator finds these through {@code META-INF/services/jakarta.validation.ConstraintValidator}.
 */
public final class DesignChecks {

    private DesignChecks() {
    }

    private static <T> boolean check(T value, ConstraintValidatorContext context,
            Function<Blackboard, Optional<String>> problem) {
        AgentProcess process = AgentProcess.get();
        if (value == null || process == null) {
            return true;
        }
        Optional<String> found = problem.apply(process);
        if (found.isEmpty()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(found.get().replace("{", "\\{").replace("$", "\\$"))
                .addConstraintViolation();
        return false;
    }

    /** A component draft cites only requirement ids the run's requirements hold. */
    public static final class Cites implements ConstraintValidator<CitesRequirements, ComponentDraft> {

        @Override
        public boolean isValid(ComponentDraft draft, ConstraintValidatorContext context) {
            return check(draft, context, board -> {
                RequirementsDocument requirements = board.last(RequirementsDocument.class);
                return DesignGuard.problem(draft, requirements == null ? null : requirements.text());
            });
        }
    }

    /** A task plan cites only requirement ids the run's component draft cites. */
    public static final class Traces implements ConstraintValidator<TracesToDraft, TaskPlan> {

        @Override
        public boolean isValid(TaskPlan plan, ConstraintValidatorContext context) {
            return check(plan, context, board -> TaskPlanGuard.problem(plan, board.last(ComponentDraft.class)));
        }
    }

    /** A traceability report covers exactly what the run's component draft cites. */
    public static final class Covers implements ConstraintValidator<CoversDraft, TraceabilityReport> {

        @Override
        public boolean isValid(TraceabilityReport report, ConstraintValidatorContext context) {
            return check(report, context, board -> TraceabilityGuard.problem(report, board.last(ComponentDraft.class),
                    board.last(TaskPlan.class)));
        }
    }
}
