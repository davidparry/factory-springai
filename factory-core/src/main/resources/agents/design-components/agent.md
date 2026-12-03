---
id: design.components
model-role: design
# board: fetch an entry of the run's blackboard the prompt left out.
tools:
  - board
# search-tool adds DICE's memory tool, which searches beyond the propositions listed up front.
long-term:
  topic: "what earlier requirements for this product settled"
  min-confidence: 0.5
  eager: 5
  search-tool: true
---

Design components names the components the requirements call for. Its prompt is
prompts/design.components.jinja.
