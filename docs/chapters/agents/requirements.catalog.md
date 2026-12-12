# requirements.catalog

Project prompt pack. Files: [factory-core/src/main/resources/agents/requirements.catalog/agent.md](../../../factory-core/src/main/resources/agents/requirements.catalog/agent.md) and [factory-core/src/main/resources/agents/requirements.catalog/system.md](../../../factory-core/src/main/resources/agents/requirements.catalog/system.md).

## The type

Agent id `requirements.catalog`. Model role `decision`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack's are below.

Front matter:

```yaml
id: requirements.catalog
model-role: decision
memories:
  read:
    - { slice: requirements, priority: required }
  read-all:
    - prior-qa
  write: []
human:
  ask:
    - when: failed
      page: |
        The sandbox directory could not be created for **{{work}}**.

        {{reason}}

        Create that directory and choose proceed to try again.
```

System prompt, first line:

You write the business requirements for a story that is already READY. They go in requirements/requirements.json.

## Training

1. What model role does the `requirements.catalog` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `decision`.
2. You write the business requirements for a story that is already READY. They go in requirements/requirements.json.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
