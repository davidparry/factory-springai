# package-info

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/package-info.java).

## The type

The design steps' structured outputs and the guards that check them: the component draft, the risks, the task plan and the traceability report, with the `RequirementsAndDraft` that shows the task-plan and traceability agents the draft their answers are checked against. `DesignGuard` fails a draft with no component, a component that cites no requirement id, or an id the requirements lack; `TaskPlanGuard` fails a task that cites an id the newest draft lacks; `TraceabilityGuard` fails a report that does not cover exactly that draft's ids, or a task plan that cites an id it lacks.

Types in this package:

- [ComponentDraft](ComponentDraft.md)
- [DesignGuard](DesignGuard.md)
- [DesignOutputs](DesignOutputs.md)
- [RequirementsAndDraft](RequirementsAndDraft.md)
- [RiskList](RiskList.md)
- [TaskPlan](TaskPlan.md)
- [TaskPlanGuard](TaskPlanGuard.md)
- [TraceabilityGuard](TraceabilityGuard.md)
- [TraceabilityReport](TraceabilityReport.md)

## Training

1. What is the package `com.davidparry.factory.domain.design` for?
2. Which types does it hold?

### Answers

1. The design steps' structured outputs and the guards that check them: the component draft, the risks, the task plan and the traceability report, with the `RequirementsAndDraft` that shows the task-plan and traceability agents the draft their answers are checked against.
2. `ComponentDraft`, `DesignGuard`, `DesignOutputs`, `RequirementsAndDraft`, `RiskList`, `TaskPlan`, `TaskPlanGuard`, `TraceabilityGuard`, `TraceabilityReport`.
