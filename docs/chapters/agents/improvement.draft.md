# improvement.draft

Project prompt pack. Files: [factory-core/src/main/resources/agents/improvement.draft/agent.md](../../../factory-core/src/main/resources/agents/improvement.draft/agent.md) and [factory-core/src/main/resources/agents/improvement.draft/system.md](../../../factory-core/src/main/resources/agents/improvement.draft/system.md).

## The type

Agent id `improvement.draft`. Model role `decision`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: improvement.draft
model-role: decision
tools: []
```

System prompt, first line:

You draft one allowlisted file change for the agent triage named.

## Training

1. What model role does the `improvement.draft` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `decision`.
2. You draft one allowlisted file change for the agent triage named.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
