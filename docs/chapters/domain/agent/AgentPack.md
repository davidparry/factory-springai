# AgentPack

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentPack.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentPack.java).

## The type

Policy loaded from one pack directory under `agents/`: model role, model settings, prompt, skills, tools, memories, scope, and the rules that ask a person. The scope says what the agent accepts; with a screen model, the prompt screen judges text sent to the factory against the scope of `readiness`, the agent that reads that text first.

Public surface:

- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, String scope, HumanRules human)`
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories)`: A pack without long-term memory, model settings, a tool contract or a scope.
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm)`: A pack without a tool contract or a scope.
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, String scope)`: A pack without `human` rules.
- `String composedSystemPrompt()`: The system prompt, then each skill under its `## Skill: <title>` heading, in pack order.

## Training

1. What is `AgentPack` responsible for?
2. Which methods does `AgentPack` expose?
3. What does the test `aPackNeedsASystemPromptAndListsEachToolOnce` cover?

### Answers

1. Policy loaded from one pack directory under `agents/`: model role, model settings, prompt, skills, tools, memories, scope, and the rules that ask a person.
2. `composedSystemPrompt`.
3. `aPackNeedsASystemPromptAndListsEachToolOnce` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentPackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentPackTest.java) is the first test of `AgentPack`. It exercises the behavior named by that method: a pack needs a system prompt and lists each tool once. Other tests in that file: `withoutSkillsThePromptIsTheSystemPromptAndMissingListsAreEmpty`, `aScopeIsTrimmedAndABlankOneRefused`, `skillsFollowThePromptUnderTheirTitles`.
