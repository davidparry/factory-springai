---
id: design.technical
model-role: design
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: required }
    - { slice: survey, priority: optional }
    - { slice: technical-design, priority: optional }
  write: []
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
---
