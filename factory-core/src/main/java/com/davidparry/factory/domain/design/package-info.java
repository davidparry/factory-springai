/**
 * The design steps' structured outputs and the guards that check them: the component draft, the
 * risks, the task plan and the traceability report, with the {@link RequirementsAndDraft} that
 * shows the task-plan and traceability agents the draft their answers are checked against.
 * {@link DesignGuard} fails a draft with no component, a component that cites no requirement id,
 * or an id the requirements lack; {@link TaskPlanGuard} fails a task that cites an id the newest
 * draft lacks; {@link TraceabilityGuard} fails a report that does not cover exactly that draft's
 * ids, or a task plan that cites an id it lacks.
 */
@ApplicationModule(id = "design", displayName = "Design", allowedDependencies = { "agent", "memory" })
package com.davidparry.factory.domain.design;

import org.springframework.modulith.ApplicationModule;
