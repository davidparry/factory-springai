# architecture.review

Project prompt pack. Files: [factory-core/src/main/resources/agents/architecture.review/agent.md](../../../factory-core/src/main/resources/agents/architecture.review/agent.md) and [factory-core/src/main/resources/agents/architecture.review/system.md](../../../factory-core/src/main/resources/agents/architecture.review/system.md).

## The type

Agent id `architecture.review`. Model role `design`. The loader reads `agent.md`, which must set `id` and `model-role`, requires a non-blank `system.md`, and loads exactly the `skills/<name>.md` files `agent.md` lists. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack's are below.

Front matter:

```yaml
id: architecture.review
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [architecture-review-guard]
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: required }
    - { slice: project, priority: required }
    - { slice: technical-design, priority: required }
    - { slice: survey, priority: preferred }
    - { slice: test-runs, priority: optional }
  # Every decision a person made, so a note on a final review reaches the agent that reads it again.
  read-all:
    - { slice: human-decisions, priority: preferred }
  write: []
# Where earlier runs found this product keeps each responsibility. Facts are new to this agent, so
# they wait, as its episodes do, for factory.memory.v2.compose.agents to name it.
long-term:
  topic: "how this product's code is organized"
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
        The architecture review stopped on **{{work}}**. Its last try failed for this reason:

        {{reason}}

        That step reads the scenarios, the unit tests, the stubs and the methods this run wrote against the requirements, the technical design and the code they touch, and sends them back when a rule is misstated or code is in the wrong place. A needs-info note can say what the review got wrong; the step reads your note on its next try. Choose proceed to try again without a note, once you have fixed what the reason names. Reject ends the run.
    - when:
        output:
          required: [verdict, final]
          properties:
            verdict:
              const: revise
            final:
              const: true
      page: |
        **{{agent}}** still asks for changes on **{{work}}**, and the tests have had every round the factory gives them:

        {{output}}

        Approve to let the scenarios, tests, stubs and methods stand as they are and let implementation begin with these findings on record. This approves only the reviewed test round, not an implementation or a verified build. Choose needs-info to have the review read them again with your note, for instance to say why a finding does not apply. Reject ends the run.
```

System prompt, first line:

The message gives the requirements, after the survey's picture of the repository, the requirements this run wrote with their acceptance criteria, the technical design, the project facts, the Cucumber scenarios, and the unit tests, stubs and methods written for them, with the conventions and outline of the code they touch.

## Training

1. What model role does the `architecture.review` pack use?
2. What is the first line of the system prompt?
3. Who loads this pack?

### Answers

1. `design`.
2. The message gives the requirements, after the survey's picture of the repository, the requirements this run wrote with their acceptance criteria, the technical design, the project facts, the Cucumber scenarios, and the unit tests, stubs and methods written for them, with the conventions and outline of the code they touch.
3. `ClasspathAgentPackLoader` reads every `classpath*:agents/*/agent.md`, its sibling `system.md` and the `skills/*.md` files it lists; `AgentComposer` joins each pack to its `AgentBinding` from `AgentConfig` when the agent catalog is built at startup.
