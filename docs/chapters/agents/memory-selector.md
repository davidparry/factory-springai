# memory-selector

Project prompt pack. Files: [factory-core/src/main/resources/agents/memory-selector/agent.md](../../../factory-core/src/main/resources/agents/memory-selector/agent.md) and [factory-core/src/main/resources/agents/memory-selector/system.md](../../../factory-core/src/main/resources/agents/memory-selector/system.md).

## The type

Agent id `memory-selector`. Model role `decision`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: memory-selector
model-role: decision
tools: []
skills: []
# It reads nothing and writes nothing: it sees only the candidate list it is given, and its choice
# is checked against that list before it is used.
memories:
  write: []
```

System prompt, first line:

You choose which memory entries another agent of a software factory should see, because they do not all fit its context window.

## Training

1. What model role does the `memory-selector` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `decision`.
2. You choose which memory entries another agent of a software factory should see, because they do not all fit its context window.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
