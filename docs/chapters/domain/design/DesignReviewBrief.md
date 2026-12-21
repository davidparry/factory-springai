# DesignReviewBrief

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignReviewBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignReviewBrief.java).

## The type

What the design review is shown: the requirements, after the survey's picture of the repository, the newest component draft with each component's responsibility, the risks, the newest task plan, and the factory's notes, which on a later round hold what the earlier rounds found.

Public surface:

- `DesignReviewBrief(String requirements, ComponentDraft draft, RiskList risks, TaskPlan plan, List<String> notes)`
- `String render()`: The agent's user message, leaving out the risks and the notes when there are none.

## Training

1. What is `DesignReviewBrief` responsible for?
2. Which methods does `DesignReviewBrief` expose?
3. Which project types use `DesignReviewBrief`?

### Answers

1. What the design review is shown: the requirements, after the survey's picture of the repository, the newest component draft with each component's responsibility, the risks, the newest task plan, and the factory's notes, which on a later round hold what the earlier rounds found.
2. `render`.
3. [AgentConfig](../../config/AgentConfig.md), [DesignReviewStep](../../adapter/graph/DesignReviewStep.md) and [FactoryRoute](../../adapter/graph/FactoryRoute.md).
