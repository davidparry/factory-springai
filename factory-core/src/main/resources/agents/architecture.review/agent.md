---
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
---
