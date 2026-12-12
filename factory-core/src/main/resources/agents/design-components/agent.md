---
id: design.components
model-role: design
# board: fetch an entry the prompt had to leave out.
tools:
  - board
  - architecture-area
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
---
