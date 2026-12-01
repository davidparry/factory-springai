---
# Only the human block is read: FixtureHumanRules asks with it in place of the shipped pack's,
# which has none, for the tests that turn it on.
id: design.components
model-role: design
human:
  notify: [local]
  ask:
    - when: { tries: 3 }
    - when:
        output:
          required: [components]
          properties:
            components:
              contains:
                required: [name]
                properties: { name: { const: Ledger } }
      page: |
        **{{agent}}** named **{{output/components/0/name}}** on **{{work}}**, and a ledger needs a
        person's approval.

        {{output}}
---
