# ImprovementWorkflow

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/ImprovementWorkflow.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/ImprovementWorkflow.java).

## The type

The improvement workflow for one stopped pass: triage, draft, and review. It runs off the factory's thread. Its own model calls are not factory runs and are not recorded.

Public surface:

- `Decision decide(LeasedPass pass, List<ReplayTurn> turns)`: Names the agent that failed, drafts one allowlisted fix, and reviews it with one redraft.

Nested record `ImprovementWorkflow.Decision`: The judgment to store, and whether review accepted a publishable draft.

- `Decision(Judgment judgment, boolean accepted)`

Implemented by [AssuredImprovement](../../adapter/assurance/AssuredImprovement.md) and [GraphImprovementWorkflow](../../adapter/graph/GraphImprovementWorkflow.md).

## Training

1. What is `ImprovementWorkflow` responsible for?
2. Which methods does `ImprovementWorkflow` expose?
3. Which classes implement `ImprovementWorkflow`?

### Answers

1. The improvement workflow for one stopped pass: triage, draft, and review.
2. `decide`.
3. `AssuredImprovement`, `GraphImprovementWorkflow`.
