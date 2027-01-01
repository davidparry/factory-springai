# readiness

Project prompt pack. Files: [factory-core/src/main/resources/agents/readiness/agent.md](../../../factory-core/src/main/resources/agents/readiness/agent.md), [factory-core/src/main/resources/agents/readiness/system.md](../../../factory-core/src/main/resources/agents/readiness/system.md) and [factory-core/src/main/resources/agents/readiness/skills/ambiguity-default.md](../../../factory-core/src/main/resources/agents/readiness/skills/ambiguity-default.md).

## The type

Agent id `readiness`. Model role `decision`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: readiness
model-role: decision
# The factory does not start unless this agent's output passes these checks.
required-checks: [readiness-guard]
# This agent reads the requirements and people's answers first, so with the screen's model on,
# text sent to the factory that is not this is refused before any agent reads it.
scope: >-
  software requirements for a product, such as user stories, acceptance criteria, business rules
  and constraints, or a person's answer to a question about them
tools: []
mcp-tools: [lookupTerm]
skills:
  - ambiguity-default
memories:
  read:
    # A verdict on part of the requirements would be worse than none, so they are never cut.
    - { slice: requirements, priority: required }
    - decisions
  read-all:
    - prior-qa
  write:
    - decisions
# What people answered on this product's earlier requirements, so the judge does not ask again.
# Verdicts on other requirements are left out: they are not evidence about this one.
long-term:
  topic: "answers and conventions for this product's requirements"
  types: [procedural, semantic]
  min-confidence: 0.5
  eager: { order: importance, limit: 5 }
  search-tool: false
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
```

System prompt, first line:

You are the readiness judge for a software factory.

## Training

1. What model role does the `readiness` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `decision`.
2. You are the readiness judge for a software factory.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
