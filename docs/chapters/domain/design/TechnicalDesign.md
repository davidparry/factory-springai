# TechnicalDesign

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesign.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesign.java).

## The type

Structured output of the design-technical agent: what the surveyed application is, the changes the task plan calls for on that stack, a Given/When/Then scenario for each change, and the choices the survey does not settle. Each change and scenario cites a requirement id the component draft cites. `TechnicalDesignGuard` refuses a design that invents the application's identity, cites an id the draft lacks, leaves a change without its scenario, or leaves open a choice the survey already settled.

Annotations: `@FitsApplication`.

Public surface:

- `TechnicalDesign(String applicationName, String language, String build, String present, List<Change> changes, List<OpenDecision> openDecisions, List<Scenario> scenarios)`

Nested record `TechnicalDesign.Change`: One change: its id, the requirement id it cites, the work, and whether the survey lacks it.

- `Change(String id, String requirementId, String summary, boolean addition)`

Nested record `TechnicalDesign.Scenario`: The technical test of one change.

- `Scenario(String id, String requirementId, String given, String when, String then)`

Nested record `TechnicalDesign.OpenDecision`: A choice the survey does not settle, with the two options it leaves open.

- `OpenDecision(String question, List<String> options)`

## Training

1. What is `TechnicalDesign` responsible for?
2. How is a `TechnicalDesign` constructed?
3. Which project types use `TechnicalDesign`?

### Answers

1. Structured output of the design-technical agent: what the surveyed application is, the changes the task plan calls for on that stack, a Given/When/Then scenario for each change, and the choices the survey does not settle.
2. `TechnicalDesign(String applicationName, String language, String build, String present, List<Change> changes, List<OpenDecision> openDecisions, List<Scenario> scenarios)`
3. [BoardTools](../../adapter/tools/BoardTools.md), [DesignChecks](../../adapter/pass/DesignChecks.md), [PassSteps](../../adapter/pass/PassSteps.md), [TechnicalDesignDocument](TechnicalDesignDocument.md) and [TechnicalDesignGuard](TechnicalDesignGuard.md).
