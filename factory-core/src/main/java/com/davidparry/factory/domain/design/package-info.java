/**
 * The design steps' structured outputs and the checks they must pass: the component draft, the
 * risks, the task plan, the traceability report and the technical design. {@link DesignGuard}
 * refuses a draft with no component, a component that cites no requirement id, or an id the
 * requirements lack; {@link TaskPlanGuard} refuses a task that cites an id the draft lacks;
 * {@link TraceabilityGuard} refuses a report that does not cover exactly that draft's ids, or a
 * task plan that cites an id it lacks; {@link TechnicalDesignGuard} refuses a design that does not
 * copy the application survey, cites an id the draft lacks, leaves a change without a
 * Given/When/Then scenario for its requirement id, or leaves open a choice the survey already
 * settled. {@link TechnicalDesignDocument} writes that design down, one section per requirement
 * id, when a change adds behavior the survey does not already contain. Each output carries its
 * check as a Jakarta constraint, so the model that wrote
 * it is told what failed and asked again.
 */
@ApplicationModule(id = "design", displayName = "Design", allowedDependencies = {})
package com.davidparry.factory.domain.design;

import org.springframework.modulith.ApplicationModule;
