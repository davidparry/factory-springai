# architecture.select

Project prompt pack. Files: [factory-core/src/main/resources/agents/architecture.select/agent.md](../../../factory-core/src/main/resources/agents/architecture.select/agent.md) and [factory-core/src/main/resources/agents/architecture.select/system.md](../../../factory-core/src/main/resources/agents/architecture.select/system.md).

## The type

Agent id `architecture.select`. Model role `review`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: architecture.select
model-role: review
tools: []
```

System prompt, first line:

The message gives the requirements and up to three options for dividing the work into components. Score every option from 0 to 100 for how well its components carry the requirements into the product: each criterion covered once, each component one responsibility, and the boundaries following the product as it stands. 100 means the option does all of that. Give the option's id exactly as the message gives it, such as `primary` or an alternative's id, not a component id or name, the score, and a short reason that points at the requirements.

## Training

1. What model role does the `architecture.select` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `review`.
2. The message gives the requirements and up to three options for dividing the work into components. Score every option from 0 to 100 for how well its components carry the requirements into the product: each criterion covered once, each component one responsibility, and the boundaries following the product as it stands. 100 means the option does all of that. Give the option's id exactly as the message gives it, such as `primary` or an alternative's id, not a component id or name, the score, and a short reason that points at the requirements.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
