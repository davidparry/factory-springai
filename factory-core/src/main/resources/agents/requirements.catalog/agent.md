---
id: requirements.catalog
model-role: decision
memories:
  read:
    - { slice: requirements, priority: required }
  read-all:
    - prior-qa
  write: []
human:
  ask:
    - when: failed
      page: |
        The catalog step stopped on **{{work}}**.

        {{reason}}

        Fix what it names, such as creating the sandbox directory, and choose proceed to try again.
    - when:
        output:
          required: [overlaps]
          properties:
            overlaps:
              minItems: 1
      page: |
        **{{agent}}** found that the request on **{{work}}** repeats or contradicts requirements already in the catalog, and wrote nothing for those behaviors.

        {{output}}

        Approve to keep the existing requirements as they are, or choose needs-info and say what to write instead, such as which requirement stands.
    - when: confirm
      page: |
        **{{agent}}** wrote these requirements into the spec catalog on **{{work}}**. Design starts only from requirements a person confirmed.

        {{reason}}

        Approve to confirm them: the spec catalog then records each one as accepted by a person and its ask as confirmed. Choose needs-info and say what to change, and the catalog step writes them again, or reject to end the run.
---
