# readiness

Project prompt pack. Files: [factory-core/src/main/resources/agents/readiness/agent.md](../../../factory-core/src/main/resources/agents/readiness/agent.md), [factory-core/src/main/resources/prompts/readiness.jinja](../../../factory-core/src/main/resources/prompts/readiness.jinja) and [factory-core/src/main/resources/prompts/readiness.system.jinja](../../../factory-core/src/main/resources/prompts/readiness.system.jinja).

## The type

Agent id `readiness`. Model role `decision`. `AgentPacks` reads `agent.md`, which must set `id` and `model-role`, and requires the prompt template `prompts/readiness.jinja`, which Embabel renders with Jinja for each try of the step, from the values `note`, `requirements` and `answers`. Its system template `prompts/readiness.system.jinja`, which reads none of them, is rendered into Embabel's system prompt, which Embabel sends in one system message with the step's memory and the reply's format, ahead of the message the prompt template renders. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

Front matter:

```yaml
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
```

System template, first line:

You are the readiness judge for a software factory.

## Training

1. What model role does the `readiness` pack use?
2. What is the first line of the system template?
3. Who loads this pack?
4. Which Embabel pieces does a call through this pack run on?

### Answers

1. `decision`.
2. You are the readiness judge for a software factory.
3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through that template, on the model the agent's role resolves to.
4. Each try of the step, in `PassSteps`, opens Embabel's prompt runner on the role `readiness`, which `FactoryRoleResolver` answers on every call with the first of the agent's `decision` models that is neither cooling down nor over a spend budget. On the `decision` role Embabel's current date is left out, so the same text gets the same prompt on any day. Embabel's Jinja renderer turns `prompts/readiness.jinja` into the message and `prompts/readiness.system.jinja` into the system prompt, Embabel's guardrails `SpendGuardRail` and `TokenBudgetGuardRail` check the prompt before it is sent, and Embabel binds the reply to the step's record. DICE's `Memory`, over the run's first context, lists its 5 most important propositions in the prompt, without the memory tool. Its pack lists no tools of its own; every MCP tool the factory's MCP clients found is added, guarded by `GuardedMcpTool`, and a `CountedTool` counts and caps each tool's calls. It has no `human` block, so its step never waits on a `PersonRequest`.
