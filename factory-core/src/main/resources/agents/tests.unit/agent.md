---
id: tests.unit
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [red-tests-guard]
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: required }
    - { slice: project, priority: required }
    - { slice: technical-design, priority: optional }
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
        The failing unit tests step stopped on **{{work}}**. Its last try failed for this reason:

        {{reason}}

        This step runs the new tests and compares them with the baseline. Failures confirmed by the decision model as expected TDD RED continue automatically. Regressions, existing failures and broken test setup must be addressed separately. A needs-info note can say what the tests got wrong; the step reads your note on its next try. Choose proceed to try again without a note once you have fixed what the reason names. Reject ends the run.
    - when:
        output:
          required: [run]
          properties:
            run:
              type: object
              required: [status]
              properties:
                status:
                  const: unverified
      page: |
        **{{agent}}** drafted tests and production stubs on **{{work}}**, but no test results were observed on this host: {{output/run/output}}

        {{output}}

        Run the tests on a host with the project's build tool, using its wrapper when available. Compare with a baseline from before the draft. Approve only when the new failures are due to missing behavior and no prior test is failing. This review does not supply the recorded test results needed for delivery. Otherwise choose needs-info and explain what failed, or reject to end the run.
---
