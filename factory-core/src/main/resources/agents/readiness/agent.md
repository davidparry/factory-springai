---
id: readiness
model-role: decision
# This agent reads the requirements and people's answers first, so with the screen's model on,
# text sent to the factory that is not this is refused before any agent reads it.
scope: >-
  software requirements for a product, such as user stories, acceptance criteria, business rules
  and constraints, or a person's answer to a question about them
tools: []
# What people answered on this product's earlier requirements, so the judge does not ask again.
# Verdicts on other requirements are left out by importance: they are not evidence about this one.
long-term:
  topic: "answers and conventions for this product's requirements"
  min-confidence: 0.5
  min-importance: 0.6
  eager: 5
  search-tool: false
---

Readiness judges whether design can start from the requirements and the answers people gave. Its
rules are prompts/readiness.system.jinja, which Embabel sends as the system prompt, and its message,
the requirements and the answers, is prompts/readiness.jinja.
