---
id: architecture.design-review
model-role: review
# The factory does not start unless this agent's output passes these checks.
required-checks: [design-review-guard]
# board: fetch an entry the prompt had to leave out. architecture-area: load one area of a large
# repository when the survey's picture is not enough.
tools:
  - board
  - architecture-area
mcp-tools: [lookupTerm]
memories:
  read:
    - { slice: requirements, priority: required }
    - decisions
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
        The design review stopped on **{{work}}**. Its last try failed for this reason:

        {{reason}}

        That step reads the component draft and the task plan against the requirements and the code the repository already holds, and sends the components or the task plan back when a component or a task is wrong. A needs-info note can say what the review got wrong; the step reads your note on its next try. Choose proceed to try again without a note, once you have fixed what the reason names. Reject ends the run.
    - when:
        output:
          required: [verdict, final]
          properties:
            verdict:
              const: revise
            final:
              const: true
      page: |
        **{{agent}}** still asks for changes on **{{work}}**, and the design has had every round the factory gives it:

        {{output}}

        Approve to let the components and the task plan stand as they are; the technical design is written with these findings among its notes. Choose needs-info to have the review read them again with your note, for instance to say why a finding does not apply. Reject ends the run.
---
