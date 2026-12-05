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
3. What does the test `aCandidateCostsNoTokensOrMoreButNeverFewer` cover?

### Answers

1. One piece of memory the planner may put in a prompt.
2. `summary`, `toString`.
3. `aCandidateCostsNoTokensOrMoreButNeverFewer` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextCandidateTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextCandidateTest.java) is the first test of `ContextCandidate`. It exercises the behavior named by that method: a candidate costs no tokens or more but never fewer.
