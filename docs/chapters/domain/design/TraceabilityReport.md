# TraceabilityReport

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityReport.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityReport.java).

## The type

Structured output of the traceability agent: the requirement ids the draft covers.

Annotations: `@CoversDraft`.

Public surface:

- `TraceabilityReport(List<String> coveredRequirementIds)`

## Training

1. What is `TraceabilityReport` responsible for?
2. How is a `TraceabilityReport` constructed?
3. Which project types use `TraceabilityReport`?

### Answers

1. Structured output of the traceability agent: the requirement ids the draft covers.
2. `TraceabilityReport(List<String> coveredRequirementIds)`
3. [DesignChecks](../../adapter/pass/DesignChecks.md), [PassSteps](../../adapter/pass/PassSteps.md) and [TraceabilityGuard](TraceabilityGuard.md).
