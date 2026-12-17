---
id: architecture.survey
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [architecture-brief-guard]
# The picture is of the repository as it stands. The incoming requirement is judged later,
# against this picture, and is not part of the picture.
memories:
  write: []
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
---
