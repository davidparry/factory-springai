# architecture.survey

Project prompt pack. Files: [factory-core/src/main/resources/agents/architecture.survey/agent.md](../../../factory-core/src/main/resources/agents/architecture.survey/agent.md) and [factory-core/src/main/resources/agents/architecture.survey/system.md](../../../factory-core/src/main/resources/agents/architecture.survey/system.md).

## The type

Agent id `architecture.survey`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: architecture.survey
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [architecture-brief-guard]
# The picture is of the repository as it stands. The incoming requirement is judged later,
# against this picture, and is not part of the picture.
memories:
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
```

System prompt, first line:

You write the architecture picture of a repository from the index you are given.

## Training

1. What model role does the `architecture.survey` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. You write the architecture picture of a repository from the index you are given.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
