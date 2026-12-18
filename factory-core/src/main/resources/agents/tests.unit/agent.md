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

        That step writes the unit tests, the step definitions, and production stubs and methods that throw until the code is written, then runs the unit's tests, and takes back what it wrote unless every new test fails for the missing production code and every test that passed before still passes. A needs-info note can say what the tests got wrong; the step reads your note on its next try. Choose proceed to try again without a note, once you have fixed what the reason names. Reject ends the run.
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
        **{{agent}}** wrote failing tests and production stubs on **{{work}}**, but this host could not run them: {{output/run/output}}

        {{output}}

        Run the unit's tests where its build tool is installed, with the wrapper when the project has one: `./mvnw test` or `./gradlew test`. Approve when every new test fails with "not implemented" or a failed assertion, and every test that passed before still passes. Otherwise choose needs-info and say how they failed, and the step writes them again; reject ends the run.
---
