---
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
---
