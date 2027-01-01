# quality.judge

Project prompt pack. Files: [factory-core/src/main/resources/agents/quality.judge/agent.md](../../../factory-core/src/main/resources/agents/quality.judge/agent.md) and [factory-core/src/main/resources/agents/quality.judge/system.md](../../../factory-core/src/main/resources/agents/quality.judge/system.md).

## The type

Agent id `quality.judge`. Model role `review`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: quality.judge
model-role: review
tools: []
```

System prompt, first line:

You score one agent's output against the criteria the message lists. You judge the output only. You do not rewrite it, and you do not decide whether it passes: the factory computes acceptance from your scores.

## Training

1. What model role does the `quality.judge` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `review`.
2. You score one agent's output against the criteria the message lists. You judge the output only. You do not rewrite it, and you do not decide whether it passes: the factory computes acceptance from your scores.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
