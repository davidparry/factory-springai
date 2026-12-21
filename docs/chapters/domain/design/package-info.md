# package-info

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/package-info.java).

## The type

The design steps' structured outputs and the guards that check them: the component draft, the risks, the task plan, the traceability report and the design review, with the briefs that show each agent what it works from: `ComponentBrief` for the components, `TaskPlanBrief` for the task plan, `RequirementsAndDraft` for traceability and the technical design, and `DesignReviewBrief` for the review. On a round the review sent back, a brief also holds the agent's own output from the round it replaces and what the review found in it. `DesignReviewGuard` fails a review whose findings point at no component or task the newest draft and plan hold, or cite a requirement id that draft lacks. `DesignGuard` fails a draft with no component, a component that cites no requirement id, or an id the requirements lack; `RiskGuard` fails a blank or repeated risk, or one that names no component or requirement id the board holds; `TaskPlanGuard` fails a task that cites an id the newest draft lacks; `TraceabilityGuard` fails a report that does not cover exactly that draft's ids, or a task plan that cites an id it lacks. `TechnicalDesign` is the last step's output. `TechnicalDesignGuard` fails one with no design, a requirement that lacks a given, a when and a then, a change that cites an id the draft lacks, or an open choice the `ApplicationSurvey` already settles. `ApplicationReader` is the port that reads the tree; the graph does not open it. Each guard here compares an answer with the requirements text or with the newest draft. None checks that the draft cites every requirement id, so a requirement the draft leaves out is missing from every later output without a failure.

Types in this package:

- [ApplicationRead](ApplicationRead.md)
- [ApplicationReader](ApplicationReader.md)
- [ApplicationSurvey](ApplicationSurvey.md)
- [ComponentBrief](ComponentBrief.md)
- [ComponentDraft](ComponentDraft.md)
- [DesignGuard](DesignGuard.md)
- [DesignOutputs](DesignOutputs.md)
- [DesignReview](DesignReview.md)
- [DesignReviewBrief](DesignReviewBrief.md)
- [DesignReviewGuard](DesignReviewGuard.md)
- [DesignTables](DesignTables.md)
- [RequirementsAndDraft](RequirementsAndDraft.md)
- [RiskGuard](RiskGuard.md)
- [RiskList](RiskList.md)
- [TaskPlan](TaskPlan.md)
- [TaskPlanBrief](TaskPlanBrief.md)
- [TaskPlanGuard](TaskPlanGuard.md)
- [TechnicalDesign](TechnicalDesign.md)
- [TechnicalDesignGuard](TechnicalDesignGuard.md)
- [TraceabilityGuard](TraceabilityGuard.md)
- [TraceabilityReport](TraceabilityReport.md)

## Training

1. What is the package `com.davidparry.factory.domain.design` for?
2. Which types does it hold?

### Answers

1. The design steps' structured outputs and the guards that check them: the component draft, the risks, the task plan, the traceability report and the design review, with the briefs that show each agent what it works from: `ComponentBrief` for the components, `TaskPlanBrief` for the task plan, `RequirementsAndDraft` for traceability and the technical design, and `DesignReviewBrief` for the review.
2. `ApplicationRead`, `ApplicationReader`, `ApplicationSurvey`, `ComponentBrief`, `ComponentDraft`, `DesignGuard`, `DesignOutputs`, `DesignReview`, `DesignReviewBrief`, `DesignReviewGuard`, `DesignTables`, `RequirementsAndDraft`, `RiskGuard`, `RiskList`, `TaskPlan`, `TaskPlanBrief`, `TaskPlanGuard`, `TechnicalDesign`, `TechnicalDesignGuard`, `TraceabilityGuard`, `TraceabilityReport`.
