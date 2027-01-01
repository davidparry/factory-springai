---
id: readiness
model-role: decision
# The factory does not start unless this agent's output passes these checks.
required-checks: [readiness-guard]
# This agent reads the requirements and people's answers first, so with the screen's model on,
# text sent to the factory that is not this is refused before any agent reads it.
scope: >-
  software requirements for a product, such as user stories, acceptance criteria, business rules
  and constraints, or a person's answer to a question about them
tools: []
mcp-tools: [lookupTerm]
skills:
  - ambiguity-default
memories:
  read:
    # A verdict on part of the requirements would be worse than none, so they are never cut.
    - { slice: requirements, priority: required }
    - decisions
  read-all:
    - prior-qa
  write:
    - decisions
# What people answered on this product's earlier requirements, so the judge does not ask again.
# Verdicts on other requirements are left out: they are not evidence about this one.
long-term:
  topic: "answers and conventions for this product's requirements"
  types: [procedural, semantic]
  min-confidence: 0.5
  eager: { order: importance, limit: 5 }
  search-tool: false
# How this agent's earlier steps ended and what they taught, kept out of its prompts until
# factory.memory.v2.compose.agents names it.
episodes: { staged: true }
---
