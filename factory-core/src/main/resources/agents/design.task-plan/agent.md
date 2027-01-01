---
id: design.task-plan
model-role: design
mcp-tools: [lookupTerm]
# The factory does not start unless this agent's output passes these checks.
required-checks: [task-plan-guard]
memories:
  read:
    - { slice: requirements, priority: required }
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
---
