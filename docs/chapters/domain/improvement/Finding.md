# Finding

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/Finding.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/Finding.java).

## The type

One thing with room for improvement, in the factory itself or in an application it works on.

Public surface:

- `Finding(String id, Category category, String scope, String area, String title, String source, String work, String evidence, Severity severity, String impact, String action, int priority, String acceptance, Status status, int seen)`
- `String FACTORY = "factory"`
- `static Finding open(Category category, String scope, String area, String title, String source, String work, String evidence, Severity severity, String impact, String action, String acceptance)`: A new open finding, whose priority follows its severity.
- `Finding moved(Status next)`
- `String line()`

Nested enum `Finding.Category`:

- `FRAMEWORK`
- `APPLICATION`

Nested enum `Finding.Status`:

- `OPEN`
- `IN_PROGRESS`
- `FIXED`
- `VERIFIED`
- `REOPENED`
- `boolean active()`: Whether the finding still asks for work.

## Training

1. What is `Finding` responsible for?
2. Which methods does `Finding` expose?
3. Which project types use `Finding`?

### Answers

1. One thing with room for improvement, in the factory itself or in an application it works on.
2. `open`, `moved`, `line`.
3. [AssuranceController](../../admin/AssuranceController.md), [FindingCandidates](FindingCandidates.md), [FindingStore](FindingStore.md) and [Lessons](../../adapter/assurance/Lessons.md).
