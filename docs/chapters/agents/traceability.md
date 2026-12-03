# traceability

Project prompt pack. Files: [factory-core/src/main/resources/agents/traceability/agent.md](../../../factory-core/src/main/resources/agents/traceability/agent.md) and [factory-core/src/main/resources/prompts/traceability.jinja](../../../factory-core/src/main/resources/prompts/traceability.jinja).

## The type

Agent id `traceability`. Model role `decision`. `AgentPacks` reads `agent.md`, which must set `id` and `model-role`, and requires the prompt template `prompts/traceability.jinja`, which Embabel renders with Jinja for each try of the step, from the requirements, people's answers, a reviewer's note and the components drafted before it. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: traceability
model-role: decision
tools: []
```

Prompt template, first line:

The message gives the requirements, then the component draft: one line per component, ending with the ids it cites.

## Training

1. What model role does the `traceability` pack use?
2. What is the first line of the prompt template?
3. Who loads this pack?

### Answers

1. `decision`.
2. The message gives the requirements, then the component draft: one line per component, ending with the ids it cites.
3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through that template, on the model the agent's role resolves to.
