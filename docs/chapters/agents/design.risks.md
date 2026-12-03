# design.risks

Project prompt pack. Files: [factory-core/src/main/resources/agents/design.risks/agent.md](../../../factory-core/src/main/resources/agents/design.risks/agent.md) and [factory-core/src/main/resources/prompts/design.risks.jinja](../../../factory-core/src/main/resources/prompts/design.risks.jinja).

## The type

Agent id `design.risks`. Model role `design`. `AgentPacks` reads `agent.md`, which must set `id` and `model-role`, and requires the prompt template `prompts/design.risks.jinja`, which Embabel renders with Jinja for each try of the step, from the requirements, people's answers, a reviewer's note and the components drafted before it. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: design.risks
model-role: design
tools: []
```

Prompt template, first line:

List the risks implied by the requirements.

## Training

1. What model role does the `design.risks` pack use?
2. What is the first line of the prompt template?
3. Who loads this pack?

### Answers

1. `design`.
2. List the risks implied by the requirements.
3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through that template, on the model the agent's role resolves to.
