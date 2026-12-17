---
id: traceability
model-role: decision
# The factory does not start unless this agent's output passes these checks.
required-checks: [traceability-guard]
memories:
  read:
    - { slice: requirements, priority: required }
    - decisions
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
---
