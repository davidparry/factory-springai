# tests.scenarios

Project prompt pack. Files: [factory-core/src/main/resources/agents/tests.scenarios/agent.md](../../../factory-core/src/main/resources/agents/tests.scenarios/agent.md) and [factory-core/src/main/resources/agents/tests.scenarios/system.md](../../../factory-core/src/main/resources/agents/tests.scenarios/system.md).

## The type

Agent id `tests.scenarios`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: tests.scenarios
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [scenario-guard]
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: required }
    - { slice: project, priority: required }
    - { slice: technical-design, priority: optional }
  write: []
# How earlier runs found this product builds and tests. Facts are new to this agent, so they wait,
# as its episodes do, for factory.memory.v2.compose.agents to name it.
long-term:
  topic: "how this product builds and tests"
  types: [semantic, procedural]
  min-confidence: 0.5
  eager: { order: importance, limit: 5 }
  staged: true
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
```

System prompt, first line:

The message gives the requirements, the requirements this run wrote with their numbered acceptance criteria, the technical design, and the project facts.

## Training

1. What model role does the `tests.scenarios` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. The message gives the requirements, the requirements this run wrote with their numbered acceptance criteria, the technical design, and the project facts.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
