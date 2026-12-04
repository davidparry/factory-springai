# design-components

Project prompt pack. Files: [factory-core/src/main/resources/agents/design-components/agent.md](../../../factory-core/src/main/resources/agents/design-components/agent.md) and [factory-core/src/main/resources/prompts/design.components.jinja](../../../factory-core/src/main/resources/prompts/design.components.jinja).

## The type

Agent id `design.components`. Model role `design`. `AgentPacks` reads `agent.md`, which must set `id` and `model-role`, and requires the prompt template `prompts/design.components.jinja`, which Embabel renders with Jinja for each try of the step, from the values `note`, `requirements` and `answers`. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack has none, so its step never waits for one.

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
4. Which Embabel pieces does a call through this pack run on?

### Answers

1. `design`.
2. You extract the components implied by a requirements document.
3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through that template, on the model the agent's role resolves to.
4. Each try of the step, in `PassSteps`, opens Embabel's prompt runner on the role `design.components`, which `FactoryRoleResolver` answers on every call with the first of the agent's `design` models that is neither cooling down nor over a spend budget. Embabel puts the current date at the head of the prompt. Embabel's Jinja renderer turns `prompts/design.components.jinja` into the message, Embabel's guardrails `SpendGuardRail` and `TokenBudgetGuardRail` check the prompt before it is sent, and Embabel binds the reply to the step's record. DICE's `Memory`, over the run's first context, lists its 5 most important propositions in the prompt, and DICE's memory tool lets the model search the rest. Its pack lists `board`, which is the `@LlmTool` method `BoardTools.boardLast`; every MCP tool the factory's MCP clients found is added, guarded by `GuardedMcpTool`, and a `CountedTool` counts and caps each tool's calls. It has no `human` block, so its step never waits on a `PersonRequest`.
