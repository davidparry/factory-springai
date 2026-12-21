---
# Only the human block is read: FixtureHumanRules asks with it in place of the shipped pack's,
# which names no inbox, for the tests that turn it on.
id: architecture.design-review
model-role: design
human:
  notify: [local]
  ask:
    - when:
        output:
          required: [verdict, final]
          properties:
            verdict: { const: revise }
            final: { const: true }
      page: |
        **{{agent}}** still asks for changes on **{{work}}**, and the design has had every round the
        factory gives it.

        {{output}}
---
