---
id: development.implement
model-role: design
human:
  ask:
    - when:
        output:
          type: object
          required: [blocker]
          properties:
            blocker:
              type: object
              required: [target]
              properties:
                target:
                  const: REQUIREMENT
      outcomes: [needs-info, reject]
      page: |
        Implementation on **{{work}}** is blocked by requirement **{{output/blocker/ref}}** in `{{output/blocker/repository}}`.

        {{output/blocker/feedback}}

        Choose needs-info and enter the complete replacement Given/When/Then criteria for this requirement, one per line. The catalog will ask you to confirm the new wording before dependent work resumes. This request cannot approve the blocker or certify delivery. Reject ends the run.
    - when: failed
      outcomes: [needs-info, reject]
      page: |
        Development on **{{work}}** stopped before it could deliver:

        {{reason}}

        Choose needs-info to correct the input named in the reason, or reject. A note that replaces a blocked requirement must contain its complete Given/When/Then criteria, one per line. A new attempt still needs independent verification.
---
