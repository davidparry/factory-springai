# package-info

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/package-info.java).

## The type

The design steps' structured outputs and the checks they must pass: the component draft, the risks, the task plan and the traceability report. `DesignGuard` refuses a draft with no component, a component that cites no requirement id, or an id the requirements lack; `TaskPlanGuard` refuses a task that cites an id the draft lacks; `TraceabilityGuard` refuses a report that does not cover exactly that draft's ids, or a task plan that cites an id it lacks. Each output carries its check as a Jakarta constraint, so the model that wrote it is told what failed and asked again.

Types in this package:

- [CitesRequirements](CitesRequirements.md)
- [ComponentDraft](ComponentDraft.md)
- [CoversDraft](CoversDraft.md)
- [DesignGuard](DesignGuard.md)
- [RiskList](RiskList.md)
- [TaskPlan](TaskPlan.md)
- [TaskPlanGuard](TaskPlanGuard.md)
- [TraceabilityGuard](TraceabilityGuard.md)
- [TraceabilityReport](TraceabilityReport.md)
- [TracesToDraft](TracesToDraft.md)

## Training

1. What is the package `com.davidparry.factory.domain.design` for?
2. Which types does it hold?

### Answers

1. The design steps' structured outputs and the checks they must pass: the component draft, the risks, the task plan and the traceability report.
2. `CitesRequirements`, `ComponentDraft`, `CoversDraft`, `DesignGuard`, `RiskList`, `TaskPlan`, `TaskPlanGuard`, `TraceabilityGuard`, `TraceabilityReport`, `TracesToDraft`.
