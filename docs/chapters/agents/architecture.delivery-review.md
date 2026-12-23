# architecture.delivery-review

Project prompt pack. Files: [factory-core/src/main/resources/agents/architecture.delivery-review/agent.md](../../../factory-core/src/main/resources/agents/architecture.delivery-review/agent.md) and [factory-core/src/main/resources/agents/architecture.delivery-review/system.md](../../../factory-core/src/main/resources/agents/architecture.delivery-review/system.md).

## The type

Agent id `architecture.delivery-review`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: architecture.delivery-review
model-role: design
```

System prompt, first line:

Review the applied production diff against the approved technical design, confirmed requirements, and reviewed scenarios and RED tests. Check that the changes put each responsibility in the right place, respect existing boundaries and conventions, and meet the intended behavior without unrelated changes. Consider the factory's independent GREEN build evidence for this exact candidate. Build success alone does not establish that the change follows the design, and your verdict does not replace the build or mark requirements implemented.

## Training

1. What model role does the `architecture.delivery-review` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. Review the applied production diff against the approved technical design, confirmed requirements, and reviewed scenarios and RED tests. Check that the changes put each responsibility in the right place, respect existing boundaries and conventions, and meet the intended behavior without unrelated changes. Consider the factory's independent GREEN build evidence for this exact candidate. Build success alone does not establish that the change follows the design, and your verdict does not replace the build or mark requirements implemented.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
