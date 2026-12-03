# design-components

Project prompt pack. Files: [factory-core/src/main/resources/agents/design-components/agent.md](../../../factory-core/src/main/resources/agents/design-components/agent.md) and [factory-core/src/main/resources/prompts/design.components.jinja](../../../factory-core/src/main/resources/prompts/design.components.jinja).

## The type

Agent id `design.components`. Model role `design`. `AgentPacks` reads `agent.md`, which must set `id` and `model-role`, and requires the prompt template `prompts/design.components.jinja`, which Embabel renders with Jinja for each try of the step, from the requirements, people's answers, a reviewer's note and the components drafted before it. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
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
```

Prompt template, first line:

You extract the components implied by a requirements document.

## Training

1. What model role does the `design-components` pack use?
2. What is the first line of the prompt template?
3. Who loads this pack?

### Answers

1. `design`.
2. You extract the components implied by a requirements document.
3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through that template, on the model the agent's role resolves to.
