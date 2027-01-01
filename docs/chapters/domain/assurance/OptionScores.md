# OptionScores

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/OptionScores.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/OptionScores.java).

## The type

The architecture reviewer's scores for every proposed alternative, in one reply.

Public surface:

- `OptionScores(List<OptionScore> scores)`
- `static void requireEvery(String compared, List<OptionScore> scores)`: Refuses a reply that left an option unscored.

## Training

1. What is `OptionScores` responsible for?
2. Which methods does `OptionScores` expose?
3. Which project types use `OptionScores`?

### Answers

1. The architecture reviewer's scores for every proposed alternative, in one reply.
2. `requireEvery`.
3. [AgentConfig](../../config/AgentConfig.md), [AssuranceSteps](../../adapter/graph/AssuranceSteps.md), [OptionNames](../../adapter/graph/OptionNames.md) and [Selection](Selection.md).
