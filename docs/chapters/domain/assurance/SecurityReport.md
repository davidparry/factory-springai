# SecurityReport

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityReport.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityReport.java).

## The type

What a checkpoint records: the review and the rating code computed from it.

Public surface:

- `SecurityReport(String checkpoint, SecurityRating rating, SecurityReview review)`
- `String BASELINE = "baseline"`
- `String ALTERNATIVES = "alternatives"`
- `String DESIGN = "design"`
- `String CODE = "code"`
- `String ACCEPTANCE = "acceptance"`
- `String IMPROVEMENT = "improvement"`
- `String STANDALONE = "standalone"`
- `static SecurityReport of(String checkpoint, SecurityReview review)`
- `boolean blocked()`: Whether a critical finding holds the run here.
- `List<String> blockers()`: The critical findings, one per line.

## Training

1. What is `SecurityReport` responsible for?
2. Which methods does `SecurityReport` expose?
3. Which project types use `SecurityReport`?

### Answers

1. What a checkpoint records: the review and the rating code computed from it.
2. `of`, `blocked`, `blockers`.
3. [AgentConfig](../../config/AgentConfig.md), [Assurance](../../adapter/assurance/Assurance.md), [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md), [AssuranceController](../../admin/AssuranceController.md), [AssuranceListener](../../adapter/assurance/AssuranceListener.md), [AssuranceSteps](../../adapter/graph/AssuranceSteps.md), [AssuredImprovement](../../adapter/assurance/AssuredImprovement.md), [AssuredRoute](../../adapter/graph/AssuredRoute.md) and 4 more.
