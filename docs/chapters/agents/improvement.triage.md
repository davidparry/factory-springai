# improvement.triage

Project prompt pack. Files: [factory-core/src/main/resources/agents/improvement.triage/agent.md](../../../factory-core/src/main/resources/agents/improvement.triage/agent.md) and [factory-core/src/main/resources/prompts/improvement.triage.jinja](../../../factory-core/src/main/resources/prompts/improvement.triage.jinja).

## The type

Agent id `improvement.triage`. Model role `decision`. `AgentPacks` reads `agent.md`, which must set `id` and `model-role`, and requires the prompt template `prompts/improvement.triage.jinja`, which Embabel renders with Jinja for each try of the step, from the value `message`. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
id: improvement.triage
model-role: decision
tools: []
```

Prompt template, first line:

You triage one stopped pass of a software factory.

## Training

1. What model role does the `improvement.triage` pack use?
2. What is the first line of the prompt template?
3. Who loads this pack?
4. Which Embabel pieces does a call through this pack run on?

### Answers

1. `decision`.
2. You triage one stopped pass of a software factory.
3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through that template, on the model the agent's role resolves to.
4. `ImprovementAgent`'s `judge` action opens Embabel's prompt runner on the role `improvement.triage`, which `FactoryRoleResolver` answers on every call with the first of the agent's `decision` models that is neither cooling down nor over a spend budget. On the `decision` role Embabel's current date is left out, so the same text gets the same prompt on any day. Embabel's Jinja renderer turns `prompts/improvement.triage.jinja` into the message and Embabel binds the reply to the step's record. The improvement agent gives it no long-term memory, no tools and no person's review.
