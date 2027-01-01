/**
 * The design steps' structured outputs and the guards that check them: the component draft, the
 * risks, the task plan, the traceability report and the design review, with the briefs that show
 * each agent what it works from: {@link ComponentBrief} for the components, {@link TaskPlanBrief}
 * for the task plan, {@link RequirementsAndDraft} for traceability and the technical design, and
 * {@link DesignReviewBrief} for the review. On a round the review sent back, a brief also holds the
 * agent's own output from the round it replaces and what the review found in it.
 * {@link DesignReviewGuard} fails a review whose findings point at no component or task the newest
 * draft and plan hold, or cite a requirement id that draft lacks.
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
@ApplicationModule(id = "design", displayName = "Design", allowedDependencies = { "agent", "assurance", "memory" })
package com.davidparry.factory.domain.design;

import org.springframework.modulith.ApplicationModule;
