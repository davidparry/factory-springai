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
        The sandbox directory could not be created for **{{work}}**.

        {{reason}}

        Create that directory and choose proceed to try again.
---
