# ReadinessStatus

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessStatus.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessStatus.java).

## The type

The readiness judge's call on a requirements document.

Public surface:

- `READY`: Design can start: an acceptance criterion is cited and no blocking question is open.
- `NEEDS_CLARIFICATION`: A human must answer the open questions before the judge looks again.

## Training

1. What is `ReadinessStatus` responsible for?
2. Which values does `ReadinessStatus` have?
3. Which project types use `ReadinessStatus`?

### Answers

1. The readiness judge's call on a requirements document.
2. `READY`, `NEEDS_CLARIFICATION`.
3. [FactoryRoute](../../adapter/graph/FactoryRoute.md), [GoldenCase](GoldenCase.md), [GoldenSet](../../adapter/agent/GoldenSet.md), [ReadinessGuard](ReadinessGuard.md), [ReadinessVerdict](ReadinessVerdict.md), [RequirementsCatalog](RequirementsCatalog.md), [RunPass](../../adapter/graph/RunPass.md) and [SurveySteps](../../adapter/graph/SurveySteps.md).
