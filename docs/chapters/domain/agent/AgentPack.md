# AgentPack

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentPack.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentPack.java).

## The type

Policy loaded from one pack directory under `agents/`: model role, model settings, prompt, skills, tools, memories, scope, and the rules that ask a person. The scope says what the agent accepts; with a screen model, the prompt screen judges text sent to the factory against the scope of `readiness`, the agent that reads that text first.

Public surface:

- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, String scope, HumanRules human, AgentContract contract, EpisodesReference episodes, CompiledProfile profile, List<String> mcpTools, boolean autoApprove)`
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories)`: A pack without long-term memory, model settings, a tool contract or a scope.
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm)`: A pack without a tool contract or a scope.
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, String scope)`: A pack without `human` rules, a contract, episodes or a profile.
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, String scope, HumanRules human, AgentContract contract, EpisodesReference episodes, CompiledProfile profile)`: A pack without `mcp-tools`.
- `AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, String scope, HumanRules human, AgentContract contract, EpisodesReference episodes, CompiledProfile profile, List<String> mcpTools)`: A pack that auto-approves a critical security proposal.
- `String composedSystemPrompt()`: The system prompt, then each skill under its `## Skill: <title>` heading, in pack order, then the profile's instructions for this agent, when it has any.
- `List<CheckId> requiredChecks()`: The checks that must be bound to the agent before the factory starts: the contract's, then those the profile's rules for this agent name.
- `List<CheckId> unboundChecks(OutputGuard<?> guard)`: The `requiredChecks()` that nothing enforces when the agent's output passes `guard`: neither the guard nor, when the pack has them, its tool contract or its `human` rules.

## Training

1. What is `AgentPack` responsible for?
2. Which methods does `AgentPack` expose?
3. What does the test `aPackNeedsASystemPromptAndListsEachToolOnce` cover?

### Answers

1. Policy loaded from one pack directory under `agents/`: model role, model settings, prompt, skills, tools, memories, scope, and the rules that ask a person.
2. `composedSystemPrompt`, `requiredChecks`, `unboundChecks`.
3. `aPackNeedsASystemPromptAndListsEachToolOnce` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentPackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentPackTest.java) is the first test of `AgentPack`. It exercises the behavior named by that method: a pack needs a system prompt and lists each tool once. Other tests in that file: `withoutSkillsThePromptIsTheSystemPromptAndMissingListsAreEmpty`, `aScopeIsTrimmedAndABlankOneRefused`, `skillsFollowThePromptUnderTheirTitles`, `theProfilesInstructionsForTheAgentFollowItsSkills`, `theRequiredChecksAreTheContractsAndThenThoseTheProfileAddsEachOnce`, `aCheckIsBoundByTheGuardOrByTheToolContractOrHumanRulesThePackHas`.
