# SecurityReview

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityReview.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityReview.java).

## The type

The Security Agent's reply at one checkpoint.

Public surface:

- `SecurityReview(String summary, double confidence, List<SecurityFinding> findings, List<String> requirements, List<OptionScore> options, List<SecurityProposal> proposals)`
- `SecurityReview(String summary, double confidence, List<SecurityFinding> findings, List<String> requirements, List<OptionScore> options)`: A reply with no proposals, for a review that found nothing or a test that records one.
- `SecurityReview with(List<SecurityFinding> found)`: This review with the findings code made ahead of the model's.
- `List<SecurityFinding> about(String subject)`: The findings that concern the whole change, or `subject` alone.
- `SecurityRating rating()`
- `boolean rejected()`: Whether the review found a weakness.
- `List<SecurityProposal> criticalProposals()`: The proposals that answer a critical finding, in the order they were written.

## Training

1. What is `SecurityReview` responsible for?
2. Which methods does `SecurityReview` expose?
3. Which project types use `SecurityReview`?

### Answers

1. The Security Agent's reply at one checkpoint.
2. `with`, `about`, `rating`, `rejected`, `criticalProposals`.
3. [AgentConfig](../../config/AgentConfig.md), [Assurance](../../adapter/assurance/Assurance.md), [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md), [AssuranceSteps](../../adapter/graph/AssuranceSteps.md), [OptionNames](../../adapter/graph/OptionNames.md), [SecurityReport](SecurityReport.md) and [Selection](Selection.md).
