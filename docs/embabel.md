# Embabel in the factory

The factory does not run its own orchestration. Embabel runs it:
- The run is an Embabel agent, and each run is an Embabel process named after its work.
- The process's blackboard is the run's state.
- Embabel's prompt runner, its waits, its snapshots and its events do the work that loops and tables of the factory's own used to do.
- Long-term memory is DICE, Embabel's memory library.

This course teaches those pieces one lesson at a time, on `REQ-1`, the work [One factory pass](asdlc-factory-run.md) follows. [The agentic lifecycle](asdlc.md) teaches what a pass decides. This course teaches what it runs on.

```mermaid
flowchart LR
  runs[EmbabelRuns] -->|createAgentProcess| process[AgentProcess REQ-1]
  pass[FactoryPass and its Stages] -->|actions| process
  process --- board[Blackboard]
  process -->|OperationContext| steps[PassSteps]
  steps -->|decisions by role| screen[DecisionService]
  steps -->|prompt runner| model[LlmService of the role]
  steps --> memory[DICE Memory]
  steps --> tools[Tools]
  process -->|waits| awaitable[Awaitable]
  process -->|snapshot| store[AgentProcessSnapshotStore]
  process -->|events| listeners[AgenticEventListeners]
```

Read the lessons in this order. Each one follows `REQ-1` through the pieces it teaches, and ends with training questions and a decision.

1. [The pass is an Embabel agent](embabel-agent.md): actions, states, the planner and the blackboard.
2. [A run is an Embabel process](embabel-process.md): the platform, the process options, the budget and the limits, and the status a process reports.
3. [The screen asks Embabel's decision service](embabel-decisions.md): multiple-choice questions, asked of the service a role names.
4. [A step asks a model](embabel-model-calls.md): the prompt runner, roles, model services, guardrails, validation and the action's retry.
5. [What a step may call](embabel-tools.md): tools, the tool-call context and MCP.
6. [Waiting for a person](embabel-waits.md): awaitables, resuming, and the snapshot that keeps a waiting run.
7. [What Embabel tells the factory](embabel-events.md): the event listeners behind notices, board events, meters, spend and the replay.
8. [What outlives a run](embabel-memory.md): contexts, and DICE's long-term memory.
9. [A second agent judges the pass](embabel-improvement.md): the improvement agent and `RepeatUntilAcceptable`.
10. [Testing code that runs on Embabel](embabel-testing.md): scripted models, a fake operation context, and the contract suites.

## The pieces, and where the factory uses them

Each group below is one entry under "Libraries in this chapter" in the chapters, with the same name.

- **Embabel agents and actions**: `@Agent`, `@Action`, `@State`, `@AchievesGoal` and `@Provided`, on [FactoryPass](chapters/adapter/pass/FactoryPass.md), [Stage](chapters/adapter/pass/Stage.md) and [ImprovementAgent](chapters/adapter/improvement/ImprovementAgent.md). Lesson 1.
- **Embabel blackboard** and **Embabel operation context**: what every action reads and writes, in [PassSteps](chapters/adapter/pass/PassSteps.md), [DesignChecks](chapters/adapter/pass/DesignChecks.md) and [PassLimits](chapters/adapter/pass/PassLimits.md). Lesson 1.
- **Embabel platform and processes**, **Embabel process ids**, **Embabel budgets and early termination** and **Embabel process repository**: [EmbabelRuns](chapters/adapter/pass/EmbabelRuns.md), [WorkIdProcessIds](chapters/adapter/pass/WorkIdProcessIds.md), [PassLimits](chapters/adapter/pass/PassLimits.md) and [RunStates](chapters/adapter/pass/RunStates.md). Lesson 2.
- **Embabel decisions**: [InputScreen](chapters/adapter/screen/InputScreen.md), [ScreenQuestions](chapters/adapter/screen/ScreenQuestions.md), [PhraseDecisions](chapters/adapter/screen/PhraseDecisions.md) and [ModelJarsDecisions](chapters/adapter/modeljars/ModelJarsDecisions.md). Lesson 3.
- **Embabel prompt runner**, **Embabel roles**, **Embabel model services**, **Embabel Claude and OpenAI models**, **Embabel model registration**, **Embabel guardrails** and **Embabel call failures**: [AgentPack](chapters/adapter/pass/AgentPack.md), [FactoryRoleResolver](chapters/adapter/llm/FactoryRoleResolver.md), [ModelServices](chapters/adapter/llm/ModelServices.md), [RoleStepModels](chapters/adapter/llm/RoleStepModels.md), [SpendGuardRail](chapters/adapter/llm/SpendGuardRail.md) and [StepFailures](chapters/adapter/pass/StepFailures.md). Lesson 4.
- **Embabel tools** and **Embabel MCP tools**: [BoardTools](chapters/adapter/tools/BoardTools.md), [FactoryTools](chapters/adapter/tools/FactoryTools.md), [CountedTool](chapters/adapter/tools/CountedTool.md), [GuardedMcpTool](chapters/adapter/tools/GuardedMcpTool.md) and [FactoryMcpMeta](chapters/adapter/tools/FactoryMcpMeta.md). Lesson 5.
- **Embabel waits** and **Embabel snapshot store**: [QuestionsRequest](chapters/adapter/pass/QuestionsRequest.md), [PersonRequest](chapters/adapter/pass/PersonRequest.md), [WaitSweeper](chapters/adapter/pass/WaitSweeper.md), [CheckedSnapshots](chapters/adapter/memory/CheckedSnapshots.md) and each backend's snapshot store. Lesson 6.
- **Embabel events** and **Embabel chat messages**: [PassEvents](chapters/adapter/pass/PassEvents.md), [BoardEventPublisher](chapters/adapter/events/BoardEventPublisher.md), [FactoryMeters](chapters/observability/FactoryMeters.md), [ModelEvents](chapters/adapter/llm/ModelEvents.md) and [ReplayRecorder](chapters/adapter/improvement/ReplayRecorder.md). Lesson 7.
- **Embabel contexts**, **DICE propositions**, **DICE proposition repository**, **DICE revision**, **DICE dream loop**, **DICE Memory**, **Embabel embeddings** and **Embabel similarity search**: [FactoryContext](chapters/adapter/memory/FactoryContext.md), [ContextPromotion](chapters/adapter/pass/ContextPromotion.md), [LongTermStepMemory](chapters/adapter/longterm/LongTermStepMemory.md), [LongTermLearning](chapters/adapter/longterm/LongTermLearning.md), [DreamLoop](chapters/adapter/longterm/DreamLoop.md) and [StoredPropositionRepository](chapters/adapter/longterm/StoredPropositionRepository.md). Lesson 8.
- **Embabel RepeatUntilAcceptable**, with `ActionContext` and `AgentInvocation`: [ImprovementAgent](chapters/adapter/improvement/ImprovementAgent.md) and [AgentImprovementWorkflow](chapters/adapter/improvement/AgentImprovementWorkflow.md). Lesson 9.

The versions are Embabel Agent 1.5.4 and DICE 0.4.0, as [the component catalog](component-catalog.md) lists them.

## Where the pieces stop

Embabel stops at the adapters. ArchUnit's `domainIsFreeOfEmbabel` rule fails the build when a class under `domain` depends on `com.embabel`. `embabelIsReachedOnlyFromAdaptersWiringAndMeters` keeps the rest of `factory-core` out too, except the adapters, the configuration and the meters. Both rules are in `factory-core`'s `ArchitectureTest`, and lesson 10 shows them. Outside `factory-core`, the backend modules implement Embabel's and DICE's storage SPIs, and the admin API in `factory-app` reads contexts and propositions through them. No ArchUnit rule covers `factory-app`.

So a domain type a lesson names is a plain record of the factory's, which an Embabel piece carries. Examples are [StepAttempt](chapters/domain/agent/StepAttempt.md), [RunStatus](chapters/domain/run/RunStatus.md) and [HumanRequest](chapters/domain/run/HumanRequest.md). Embabel's blackboard holds the record, but the record knows nothing of Embabel.

## Training in the chapters

Every chapter whose code imports Embabel or DICE explains each piece it uses under "Libraries in this chapter". It ends with a fourth training question, "Which Embabel pieces does it use, and where?", answered from the code: which members each class annotates, which types implement it, and which members use it. Every agent pack's chapter asks which pieces a call through the pack runs on: its role, its templates, its long-term memory, its tools and its waits.

When a lesson and a chapter disagree, trust the chapter. It is generated from the source, and the source wins, so fix the lesson.

## Training

1. Which Embabel piece holds a run's state?
2. Where in the factory's code may an Embabel type appear?
3. Where does a chapter say which Embabel pieces a type uses?

### Answers

1. The process's blackboard. It holds the requirements, the stage, every try of every step, each step's output, and people's answers and decisions. The snapshot store keeps it while the run waits and once it ends.
2. In `factory-core`, only in the adapters, the configuration and the meters, and never in `domain`, as ArchUnit checks. The backend modules' adapters and the admin API in `factory-app` use Embabel's and DICE's SPIs too.
3. Under "Libraries in this chapter", one entry per piece, and in the answer to its fourth training question.

## Exercise

A teammate proposes a table that counts each step's failed tries, so a failing `design.components` stops after three. Decide which Embabel pieces already do this, and where the count lives.

### Answer

Embabel's action retry does it.
- `FactoryPass.design` names its retry with `actionRetryPolicyExpression`. That is `factory.runs.retry`: 3 attempts, the first pause 1 second, doubling up to 8 seconds.
- A failed try records a [StepAttempt](chapters/domain/agent/StepAttempt.md) on the blackboard. `PassSteps` then throws `ActionException.Transient`, which Embabel's retry answers by running the action again.
- `PassSteps` counts the failed attempts in a row on the blackboard, and the third escalates the run with `consecutive-failures`.

The count lives on the run's blackboard, and the process's snapshot keeps it, so no table is needed. Lesson 4 follows one such retry.
