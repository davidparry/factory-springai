# design-components

Project prompt pack. Files: [factory-core/src/main/resources/agents/design-components/agent.md](../../../factory-core/src/main/resources/agents/design-components/agent.md), [factory-core/src/main/resources/agents/design-components/system.md](../../../factory-core/src/main/resources/agents/design-components/system.md) and [factory-core/src/main/resources/agents/design-components/skills/only-required-components.md](../../../factory-core/src/main/resources/agents/design-components/skills/only-required-components.md).

## The type

Agent id `design.components`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: design.components
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [design-guard]
# board: fetch an entry the prompt had to leave out.
tools:
  - board
  - architecture-area
mcp-tools: [lookupTerm]
skills:
  - only-required-components
memories:
  read:
    - { slice: requirements, priority: required }
    - decisions
  write: []
# search-tool adds the memory tool, which searches beyond the propositions listed up front.
long-term:
  topic: "what earlier requirements for this product settled"
  types: [semantic, procedural, episodic]
  min-confidence: 0.5
  eager: { order: importance, limit: 5 }
  search-tool: true
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
```

System prompt, first line:

You extract the components implied by a requirements document.

## Training

1. What model role does the `design-components` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. You extract the components implied by a requirements document.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
