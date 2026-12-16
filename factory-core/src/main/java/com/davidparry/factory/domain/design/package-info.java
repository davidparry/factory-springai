/**
 * The design steps' structured outputs and the guards that check them: the component draft, the
 * risks, the task plan and the traceability report, with the {@link RequirementsAndDraft} that
 * shows the task-plan and traceability agents the draft their answers are checked against.
 * {@link DesignGuard} fails a draft with no component, a component that cites no requirement id,
 * or an id the requirements lack; {@link RiskGuard} fails a blank or repeated risk, or one that
 * names no component or requirement id the board holds; {@link TaskPlanGuard} fails a task that
 * cites an id the newest draft lacks; {@link TraceabilityGuard} fails a report that does not cover exactly that draft's
 * ids, or a task plan that cites an id it lacks. {@link TechnicalDesign} is the last step's
 * output. {@link TechnicalDesignGuard} fails one with no design, a requirement that lacks a
 * given, a when and a then, a change that cites an id the draft lacks, or an open choice the
 * {@link ApplicationSurvey} already settles. {@link ApplicationReader} is the port that reads
 * the tree; the graph does not open it. Each guard here compares an answer with the requirements
 * text or with the newest draft. None checks that the draft cites every requirement id, so a
 * requirement the draft leaves out is missing from every later output without a failure.
 */
@ApplicationModule(id = "design", displayName = "Design", allowedDependencies = { "agent", "memory" })
package com.davidparry.factory.domain.design;

import org.springframework.modulith.ApplicationModule;
