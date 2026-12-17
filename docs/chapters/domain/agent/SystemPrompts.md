# SystemPrompts

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/SystemPrompts.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/SystemPrompts.java).

## The type

How a system prompt is put together, the same for a pack and for the spec composed from it.

Package-private and protected members:

- `static String compose(String prompt, List<Skill> skills, String profile)`: `prompt`, then each skill under its `## Skill: <title>` heading, in order, then `profile`, the profile's instructions for the agent, when there are any.

## Training

1. What is `SystemPrompts` responsible for?
2. Which package-private or protected methods does `SystemPrompts` declare?
3. Which project types use `SystemPrompts`?

### Answers

1. How a system prompt is put together, the same for a pack and for the spec composed from it.
2. `compose`.
3. [AgentPack](AgentPack.md) and [AgentSpec](AgentSpec.md).
