---
# Only the human block is read: FixtureHumanRules asks with it in place of the shipped pack's,
# which has none, for the tests that turn it on.
id: design.risks
model-role: design
human:
  notify: [local]
  ask:
    - when: always
---
