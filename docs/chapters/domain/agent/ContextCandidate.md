# ContextCandidate

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextCandidate.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextCandidate.java).

## The type

One piece of memory the planner may put in a prompt.

Public surface:

- `ContextCandidate(String id, String section, String text, ReadPriority priority, long position, int tokens)`
- `String summary()`: The first non-blank line, cut short: what the selector sees instead of the whole entry.
- `String toString()`: Never the text: candidates may be logged while the prompt is debugged.

## Training

1. What is `ContextCandidate` responsible for?
2. Which methods does `ContextCandidate` expose?
3. What does the test `aCandidateSummaryIsItsFirstLineCutShortAndItsStringFormHidesTheText` cover?

### Answers

1. One piece of memory the planner may put in a prompt.
2. `summary`, `toString`.
3. `aCandidateSummaryIsItsFirstLineCutShortAndItsStringFormHidesTheText` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java): A `ContextCandidate`'s summary is its first non-blank line cut to `SUMMARY_LENGTH` characters, and its string form leaves the text out.
