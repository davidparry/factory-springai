# tests.setup

Project prompt pack. Files: [factory-core/src/main/resources/agents/tests.setup/agent.md](../../../factory-core/src/main/resources/agents/tests.setup/agent.md) and [factory-core/src/main/resources/agents/tests.setup/system.md](../../../factory-core/src/main/resources/agents/tests.setup/system.md).

## The type

Agent id `tests.setup`. Model role `decision`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack's are below.

Front matter:

```yaml
id: tests.setup
model-role: decision
# The factory does not start unless this agent's output passes these checks.
required-checks: [test-setup-guard]
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: required }
    - { slice: project, priority: required }
    - { slice: test-runs, priority: optional }
  write: []
# How earlier runs found this product builds and tests. Facts are new to this agent, so they wait,
# as its episodes do, for factory.memory.v2.compose.agents to name it.
long-term:
  topic: "how this product builds and tests"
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
        The test setup step stopped on **{{work}}**. Its last try failed for this reason:

        {{reason}}

        That step adds a unit-test framework and Cucumber to each unit's build with the recipes the checkout's spec server offers, then runs the unit's tests, and takes back what it wrote when a gap stays open or the build breaks. A needs-info note can say how this project builds and tests, or which recipe a unit needs; the step reads your note on its next try. Choose proceed to try again without a note, once you have fixed what the reason names. Reject ends the run.
```

System prompt, first line:

The message gives the requirements and the project facts: each checkout's units, how each one builds, the test frameworks it declares and whether its build runs them, where its sources and features go, its gaps, and the recipes that close them.

## Training

1. What model role does the `tests.setup` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `decision`.
2. The message gives the requirements and the project facts: each checkout's units, how each one builds, the test frameworks it declares and whether its build runs them, where its sources and features go, its gaps, and the recipes that close them.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
