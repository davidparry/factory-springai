# traceability

Project prompt pack. Files: [factory-core/src/main/resources/agents/traceability/agent.md](../../../factory-core/src/main/resources/agents/traceability/agent.md) and [factory-core/src/main/resources/agents/traceability/system.md](../../../factory-core/src/main/resources/agents/traceability/system.md).

## The type

Agent id `traceability`. Model role `decision`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: traceability
model-role: decision
# The factory does not start unless this agent's output passes these checks.
required-checks: [traceability-guard]
memories:
  read:
    - { slice: requirements, priority: required }
    - decisions
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
```

System prompt, first line:

The message gives the requirements, then the component draft: one line per component, ending with the ids it cites.

## Training

1. What model role does the `traceability` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `decision`.
2. The message gives the requirements, then the component draft: one line per component, ending with the ids it cites.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
