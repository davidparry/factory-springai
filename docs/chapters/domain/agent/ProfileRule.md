# ProfileRule

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ProfileRule.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ProfileRule.java).

## The type

One rule of a profile: what an agent must, should or may do, for every agent or for the ones named. A hard constraint names the checks that enforce it, because its text is not sent to the model; a rule of another kind may name checks too, which then must be bound like a pack's.

Public surface:

- `ProfileRule(String id, RuleKind kind, String text, List<AgentId> agents, List<CheckId> checks)`
- `boolean appliesTo(AgentId agent)`: Whether the rule is for `agent`.

## Training

1. What is `ProfileRule` responsible for?
2. Which methods does `ProfileRule` expose?
3. What does the test `aRuleIsTrimmedAndOneForNoAgentInParticularIsForEveryAgent` cover?

### Answers

1. One rule of a profile: what an agent must, should or may do, for every agent or for the ones named.
2. `appliesTo`.
3. `aRuleIsTrimmedAndOneForNoAgentInParticularIsForEveryAgent` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ProfileRuleTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ProfileRuleTest.java) is the first test of `ProfileRule`. It exercises the behavior named by that method: a rule is trimmed and one for no agent in particular is for every agent. Other tests in that file: `aRuleForNamedAgentsIsForThemAlone`, `aRuleCoversTheAgentsOfAnotherWhenItIsForAtLeastTheSameOnes`, `aHardConstraintNamesTheChecksThatEnforceIt`, `aRuleNeedsAnIdAKindATextAndEachAgentAndCheckOnce`, `aSourceWithoutRulesHoldsNone`.
