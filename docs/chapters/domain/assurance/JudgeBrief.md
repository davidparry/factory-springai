# JudgeBrief

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/JudgeBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/JudgeBrief.java).

## The type

Everything the shared judge reads about one output. Each part is cut to a fixed length, so a judgment's cost is bounded.

Public surface:

- `JudgeBrief(String agent, Rubric rubric, String requirements, String task, String upstream, List<String> tools, String earlier, String output)`
- `int PART = 6000`: The most characters of any one part.
- `String render()`

## Training

1. What is `JudgeBrief` responsible for?
2. Which methods does `JudgeBrief` expose?
3. Which project types use `JudgeBrief`?

### Answers

1. Everything the shared judge reads about one output.
2. `render`.
3. [AgentConfig](../../config/AgentConfig.md), [AssuranceConfig](../../config/AssuranceConfig.md), [JudgeGate](../../adapter/assurance/JudgeGate.md) and [SecurityBrief](SecurityBrief.md).
