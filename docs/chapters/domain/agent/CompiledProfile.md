# CompiledProfile

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/CompiledProfile.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/CompiledProfile.java).

## The type

The rules a `ProfileCompiler` settled on, strongest kind first and by id within a kind, so the same rules give the same instructions and the same revision wherever they were written. The revision is the SHA-256 of the rules' canonical form.

Public surface:

- `static CompiledProfile empty()`: A profile without rules: every agent's prompt and checks are its pack's alone.
- `List<ProfileRule> rules()`
- `String revision()`
- `String instructionsFor(AgentId agent)`: What `agent`'s system prompt ends with: each rule for it that is sent to a model, under a `## Profile` heading; empty when there is none, so the prompt is its pack's alone.
- `Set<CheckId> checksFor(AgentId agent)`: The checks the rules for `agent` name, by id.
- `void requireKnownAgents(Collection<AgentId> known)`: Fails, naming each rule, when a rule is for an agent `known` does not hold.
- `boolean equals(Object other)`
- `int hashCode()`
- `String toString()`

## Training

1. What is `CompiledProfile` responsible for?
2. Which methods does `CompiledProfile` expose?
3. What does the test `anEmptyProfileAddsNothingToAnyAgent` cover?

### Answers

1. The rules a `ProfileCompiler` settled on, strongest kind first and by id within a kind, so the same rules give the same instructions and the same revision wherever they were written.
2. `empty`, `rules`, `revision`, `instructionsFor`, `checksFor`, `requireKnownAgents`, `equals`, `hashCode`, `toString`.
3. `anEmptyProfileAddsNothingToAnyAgent` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/CompiledProfileTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/CompiledProfileTest.java) is the first test of `CompiledProfile`. It exercises the behavior named by that method: an empty profile adds nothing to any agent. Other tests in that file: `anAgentIsSentTheRulesForItStrongestFirstUnderOneHeading`, `anAgentWhoseOnlyRulesAreHardConstraintsIsSentNothing`, `anAgentsChecksAreThoseItsRulesNameInIdOrder`, `everyRuleForAnAgentNoPackDefinesIsNamed`, `theRevisionChangesWithEveryFieldOfARule`.
