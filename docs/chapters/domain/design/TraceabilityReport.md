# TraceabilityReport

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityReport.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityReport.java).

## The type

Structured output of the traceability agent: the requirement ids the draft covers.

Public surface:

- `TraceabilityReport(List<String> coveredRequirementIds)`
- `static TraceabilityReport of(ComponentDraft draft)`: Every requirement id `draft` cites, once, in draft order.

## Training

1. What is `TraceabilityReport` responsible for?
2. Which methods does `TraceabilityReport` expose?
3. What does the test `aReportThatCoversNothingListsNothing` cover?

### Answers

1. Structured output of the traceability agent: the requirement ids the draft covers.
2. `of`.
3. `aReportThatCoversNothingListsNothing` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TraceabilityReportTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TraceabilityReportTest.java) is the first test of `TraceabilityReport`. It exercises the behavior named by that method: a report that covers nothing lists nothing.
