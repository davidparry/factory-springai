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
        The catalog step stopped on **{{work}}**.

        {{reason}}

        Fix what it names, such as creating the sandbox directory, and choose proceed to try again.
    - when:
        output:
          required: [overlaps]
          properties:
            overlaps:
              minItems: 1
      page: |
        **{{agent}}** found that the request on **{{work}}** repeats or contradicts requirements already in the catalog, and wrote nothing for those behaviors.

        {{output}}

        Approve to keep the existing requirements as they are, or choose needs-info and say what to write instead, such as which requirement stands.
    - when: confirm
      page: |
        **{{agent}}** wrote these requirements into the spec catalog on **{{work}}**. Design starts only from requirements a person confirmed.

        {{reason}}

        Approve to confirm them: the spec catalog then records each one as accepted by a person and its ask as confirmed. Choose needs-info and say what to change, and the catalog step writes them again, or reject to end the run.
```

System prompt, first line:

You write the business requirements for a story that is already READY. They go in the spec catalog: requirements/requirements.json and the files it includes.

## Training

1. What model role does the `requirements.catalog` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `decision`.
2. You write the business requirements for a story that is already READY. They go in the spec catalog: requirements/requirements.json and the files it includes.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
