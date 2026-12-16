---
id: design.technical
model-role: design
# board: fetch an entry of the run's blackboard the prompt left out.
tools:
  - board
human:
  ask:
    - when: failed
      page: |
        **{{agent}}** on **{{work}}** cannot survey the application: **{{reason}}**.

        Say where the application is, as a local directory or a public git URL.
    - when:
        output:
          type: object
          required: [openDecisions]
          properties:
            openDecisions:
              type: array
              minItems: 1
      page: |
        **{{agent}}** left a technology choice open on **{{work}}**.

        {{output}}
---

Technical design reads the application the run points at and says how to carry the task plan out
on the stack that application already uses. Its prompt is prompts/design.technical.jinja.
