# requirements.catalog

Project prompt pack. Files: [factory-core/src/main/resources/agents/requirements.catalog/agent.md](../../../factory-core/src/main/resources/agents/requirements.catalog/agent.md) and [factory-core/src/main/resources/agents/requirements.catalog/system.md](../../../factory-core/src/main/resources/agents/requirements.catalog/system.md).

## The type

Agent id `requirements.catalog`. Model role `decision`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack's are below.

Front matter:

```yaml
id: requirements.catalog
model-role: decision
mcp-tools: [lookupTerm]
# The factory does not start unless this agent's output passes these checks.
required-checks: [catalog-guard]
memories:
  read:
    - { slice: requirements, priority: required }
  read-all:
    - prior-qa
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
human:
  ask:
    - when: failed
      page: |
        The catalog step stopped on **{{work}}**. Its last try failed for this reason:

        {{reason}}

        Choose needs-info and tell the catalog step what it got wrong, such as which behaviors the request asks for, or that the catalog held no requirement yet; it reads your note on its next try. Choose proceed to try again without a note, once you have fixed what the reason names, such as a sandbox directory that could not be created. Reject ends the run.
    - when:
        output:
          required: [overlaps]
          properties:
            overlaps:
              minItems: 1
      page: |
        **{{agent}}** found that the request on **{{work}}** repeats or contradicts requirements already in the spec catalog. It wrote nothing for those behaviors, and it changed none of these requirements:

        {{output/overlaps}}

        It wrote the request's other behaviors as new requirements:

        {{output/criteria}}

        Approve to keep the existing requirements as they are. Choose needs-info and say what to write instead, such as which requirement stands, or what new requirement to write in its place; the catalog step reads your note on its next try. Reject ends the run.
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
