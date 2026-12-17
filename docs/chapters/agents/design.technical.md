# design.technical

Project prompt pack. Files: [factory-core/src/main/resources/agents/design.technical/agent.md](../../../factory-core/src/main/resources/agents/design.technical/agent.md) and [factory-core/src/main/resources/agents/design.technical/system.md](../../../factory-core/src/main/resources/agents/design.technical/system.md).

## The type

Agent id `design.technical`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack's are below.

Front matter:

```yaml
id: design.technical
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [technical-design-guard]
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: required }
    - { slice: survey, priority: optional }
    - { slice: technical-design, priority: optional }
  write: []
# What earlier requirements settled about technology. Facts are new to this agent, so they wait,
# as its episodes do, for factory.memory.v2.compose.agents to name it.
long-term:
  topic: "the technology choices, interfaces and versions this product settled"
  types: [semantic, procedural]
  min-confidence: 0.5
  eager: { order: importance, limit: 5 }
  staged: true
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
human:
  ask:
    - when: failed
      page: |
        The technical design step stopped on **{{work}}**. Its last try failed for this reason:

        {{reason}}

        That step reads the folder named by this session id, including a checkout inside it. A needs-info note can name a local directory or a public https URL, or tell the step what it got wrong; it reads your note on its next try.
    - when:
        output:
          required: [openDecisions]
          properties:
            openDecisions:
              minItems: 1
      page: |
        **{{agent}}** left a technology choice open on **{{work}}**.

        {{output}}

        Choose one and approve, or send the choice back with needs-info.
```

System prompt, first line:

The message gives the requirements, the component draft, and an application survey.

## Training

1. What model role does the `design.technical` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. The message gives the requirements, the component draft, and an application survey.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
