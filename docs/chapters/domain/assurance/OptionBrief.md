# OptionBrief

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/OptionBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/OptionBrief.java).

## The type

The alternatives the architecture reviewer scores in one call.

Public surface:

- `OptionBrief(String text)`
- `String render()`
- `List<String> optionIds()`: The option ids a compared draft lists, each as a heading `Option <id>`.
- `static List<String> idsIn(String compared)`: The option ids `compared` lists, in the order they appear.

## Training

1. What is `OptionBrief` responsible for?
2. Which methods does `OptionBrief` expose?
3. Which project types use `OptionBrief`?

### Answers

1. The alternatives the architecture reviewer scores in one call.
2. `render`, `optionIds`, `idsIn`.
3. [AgentConfig](../../config/AgentConfig.md), [AssuranceSteps](../../adapter/graph/AssuranceSteps.md), [AssuredRoute](../../adapter/graph/AssuredRoute.md) and [OptionScores](OptionScores.md).
