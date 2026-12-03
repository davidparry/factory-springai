# HumanRulebook

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanRulebook.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanRulebook.java).

## The type

The `human` rules of every pack, by agent. An agent without rules never asks a person.

Public surface:

- `HumanRules rules(AgentId agent)`: The rules of `agent`; none when its pack has no `human` block.
- `Map<AgentId, HumanRules> all()`: Every agent with rules, and its rules.
- `static HumanRulebook of(Map<AgentId, HumanRules> rules)`: `rules`, without the agents whose block is empty.
- `static HumanRulebook none()`: No agent asks a person.

## Training

1. What is `HumanRulebook` responsible for?
2. Which methods does `HumanRulebook` expose?
3. Which project types use `HumanRulebook`?

### Answers

1. The `human` rules of every pack, by agent.
2. `rules`, `all`, `of`, `none`.
3. [AgentPacks](../../adapter/pass/AgentPacks.md), [HitlConfig](../../config/HitlConfig.md), [HumanRequests](../../adapter/pass/HumanRequests.md) and [RunConfig](../../config/RunConfig.md).
