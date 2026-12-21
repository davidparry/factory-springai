# ComponentBrief

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/ComponentBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/ComponentBrief.java).

## The type

What the design-components agent is shown: the requirements, after the survey's picture of the repository, and on a round the design review sent back, the draft of the round it replaces and what the review found in it. The first round's message is the requirements text alone. Blank text is refused.

Public surface:

- `ComponentBrief(String text, ComponentDraft previous, List<String> notes)`
- `ComponentBrief(String text)`: The first round's brief: the requirements alone.
- `String render()`: The agent's user message: the text as it is, then the earlier draft and the notes when there are any.

## Training

1. What is `ComponentBrief` responsible for?
2. Which methods does `ComponentBrief` expose?
3. Which project types use `ComponentBrief`?

### Answers

1. What the design-components agent is shown: the requirements, after the survey's picture of the repository, and on a round the design review sent back, the draft of the round it replaces and what the review found in it.
2. `render`.
3. [AgentConfig](../../config/AgentConfig.md) and [FactoryRoute](../../adapter/graph/FactoryRoute.md).
