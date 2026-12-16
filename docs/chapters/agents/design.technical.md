# design.technical

Project prompt pack. Files: [factory-core/src/main/resources/agents/design.technical/agent.md](../../../factory-core/src/main/resources/agents/design.technical/agent.md) and [factory-core/src/main/resources/prompts/design.technical.jinja](../../../factory-core/src/main/resources/prompts/design.technical.jinja).

## The type

Agent id `design.technical`. Model role `design`. `AgentPacks` reads `agent.md`, which must set `id` and `model-role`, and requires the prompt template `prompts/design.technical.jinja`, which Embabel renders with Jinja for each try of the step, from the values `note`, `requirements`, `components`, `tasks`, `trace`, `surveyName`, `surveyLanguage`, `surveyBuild`, `surveyPresent`, `surveySettled` and `surveyEntries`. A `human` block in the front matter holds the rules that stop the run at this agent's step for a person's decision, with the page, outcomes, answer form and inboxes of each; this pack's are below.

Front matter:

```yaml
id: design.technical
model-role: design
# board: fetch an entry of the run's blackboard the prompt left out.
tools:
  - board
human:
  ask:
    - when: failed
      page: |
        **{{agent}}** on **{{work}}** cannot survey the application: **{{reason}}**.

        Say where the application is, as a local directory or a public git URL.
    - when:
        output:
          type: object
          required: [openDecisions]
          properties:
            openDecisions:
              type: array
              minItems: 1
      page: |
        **{{agent}}** left a technology choice open on **{{work}}**.

        {{output}}
```

Prompt template, first line:

The message gives the requirements, the component draft, the task plan, the ids the trace covers, and a survey of the application the run points at.

## Training

1. What model role does the `design.technical` pack use?
2. What is the first line of the prompt template?
3. Who loads this pack?
4. Which Embabel pieces does a call through this pack run on?

### Answers

1. `design`.
2. The message gives the requirements, the component draft, the task plan, the ids the trace covers, and a survey of the application the run points at.
3. `AgentPacks` reads every `classpath*:agents/*/agent.md` at startup and checks that its template `prompts/<id>.jinja` exists; each try of the step asks Embabel for the agent's object through that template, on the model the agent's role resolves to.
4. Each try of the step, in `PassSteps`, opens Embabel's prompt runner on the role `design.technical`, which `FactoryRoleResolver` answers on every call with the first of the agent's `design` models that is neither cooling down nor over a spend budget. Embabel puts the current date at the head of the prompt. Embabel's Jinja renderer turns `prompts/design.technical.jinja` into the message, Embabel's guardrails `SpendGuardRail` and `TokenBudgetGuardRail` check the prompt before it is sent, and Embabel binds the reply to the step's record. DICE's `Memory`, over the run's first context, lists its 5 most important propositions in the prompt, without the memory tool. Its pack lists `board`, which is the `@LlmTool` method `BoardTools.boardLast`; every MCP tool the factory's MCP clients found is added, guarded by `GuardedMcpTool`, and a `CountedTool` counts and caps each tool's calls. Its `human` block can hold the run on a `PersonRequest`, an Embabel `Awaitable`.
