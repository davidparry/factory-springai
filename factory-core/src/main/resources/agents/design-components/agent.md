---
id: design.components
model-role: design
# The factory does not start unless this agent's output passes these checks.
required-checks: [design-guard]
# board: fetch an entry the prompt had to leave out.
tools:
  - board
  - architecture-area
mcp-tools: [lookupTerm]
skills:
  - only-required-components
memories:
  read:
    - { slice: requirements, priority: required }
    - decisions
  write: []
# search-tool adds the memory tool, which searches beyond the propositions listed up front.
long-term:
  topic: "what earlier requirements for this product settled"
  types: [semantic, procedural, episodic]
  min-confidence: 0.5
  eager: { order: importance, limit: 5 }
  search-tool: true
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
---
