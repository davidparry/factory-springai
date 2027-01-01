# security.review

Project prompt pack. Files: [factory-core/src/main/resources/agents/security.review/agent.md](../../../factory-core/src/main/resources/agents/security.review/agent.md) and [factory-core/src/main/resources/agents/security.review/system.md](../../../factory-core/src/main/resources/agents/security.review/system.md).

## The type

Agent id `security.review`. Model role `review`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: security.review
model-role: review
auto-approve: true
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: preferred }
    - { slice: survey, priority: preferred }
  write: []
```

System prompt, first line:

You assess the security of the work in the message at the checkpoint it names. The evidence section is what code already established about the repository and about the factory's own permissions, and the findings code already made stand whatever you say. Read the work as an attacker would: authentication, authorization, secrets, injection, exposure, dependencies, logging and failure handling.

## Training

1. What model role does the `security.review` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `review`.
2. You assess the security of the work in the message at the checkpoint it names. The evidence section is what code already established about the repository and about the factory's own permissions, and the findings code already made stand whatever you say. Read the work as an attacker would: authentication, authorization, secrets, injection, exposure, dependencies, logging and failure handling.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
