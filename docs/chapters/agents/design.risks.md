# design.risks

Project prompt pack. Files: [factory-core/src/main/resources/agents/design.risks/agent.md](../../../factory-core/src/main/resources/agents/design.risks/agent.md) and [factory-core/src/main/resources/agents/design.risks/system.md](../../../factory-core/src/main/resources/agents/design.risks/system.md).

## The type

Agent id `design.risks`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: design.risks
model-role: design
mcp-tools: [lookupTerm]
# The factory does not start unless this agent's output passes these checks.
required-checks: [risk-guard]
memories:
  read:
    - { slice: requirements, priority: required }
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
```

System prompt, first line:

List the risks implied by the requirements.

## Training

1. What model role does the `design.risks` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. List the risks implied by the requirements.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
