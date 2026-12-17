# ArchitectureBriefGuard

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureBriefGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureBriefGuard.java).

## The type

Checks the architecture survey's brief. The survey agent is only called with a non-empty index of the checkout, so its brief needs a narrative; an empty one would leave every later step without the picture it was asked for. A blank narrative fails the attempt as `schema-invalid`, and the retry is told why.

Public surface:

- `CheckId CHECK = new CheckId("architecture-brief-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `Set<CheckId> checks()`
- `ArchitectureBrief verify(ArchitectureBrief output)`

## Training

1. What is `ArchitectureBriefGuard` responsible for?
2. Which methods does `ArchitectureBriefGuard` expose?
3. What does the test `aNarrativeIsKept` cover?

### Answers

1. Checks the architecture survey's brief.
2. `checks`, `verify`.
3. `aNarrativeIsKept` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/ArchitectureBriefGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/ArchitectureBriefGuardTest.java) is the first test of `ArchitectureBriefGuard`. It exercises the behavior named by that method: a narrative is kept. Other tests in that file: `aSurveyThatWroteNoNarrativeIsRefusedSoTheRetryIsToldWhy`.
