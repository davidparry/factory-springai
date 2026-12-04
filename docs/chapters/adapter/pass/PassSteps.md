# PassSteps

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSteps.java).

## The type

What each stage of a run does. The screen reads every text a person or a context put on the blackboard; the readiness agent judges the requirements round by round; the design agents run in order, each on what the one before wrote.

Public surface:

- `PassSteps(AgentPacks packs, InputScreen screen, PassSettings settings, PassLimits limits, HumanRequests requests, StepModels models, StepMemory memory, StepTools tools, JsonMapper json, Clock clock, PassListener listener)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `PassSteps`: `OperationContext` in `screen`, `judge`, `design`, `afterVerdict` and 10 more.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `PassSteps`: `PromptRunner` in `attempt`; `LlmInvocation` in `modelUsed`.
- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `PassSteps`: `ToolControlFlowSignal` in `controlsFlow`.
- **Embabel call failures.** What a failed model call or action throws. A reply Embabel cannot bind to the record is an InvalidLlmReturnFormatException or InvalidLlmReturnTypeException, an empty one an EmptyLlmResponseException, and a tool loop past its iterations a MaxIterationsExceededException; StepFailures gives each one a reason code. PassSteps throws ActionException.Transient for a failed try, which Embabel's action retry runs again after its backoff. In `PassSteps`: `ActionException` in `failed`.
- **Embabel blackboard.** A process's working memory: the typed objects its actions take and return, oldest first. last reads the newest object of a type, objectsOfType reads them all, and a hidden object stays out of what the planner and the actions see. A run's blackboard holds its requirements, people's answers and decisions, each step's tries and output, and its stage, and the factory reads a run's state from it rather than from tables of its own. In `PassSteps`: `Blackboard` in `texts` and `requirements`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `PassSteps` constructor takes `JsonMapper`.

## Training

1. What is `PassSteps` responsible for?
2. Where does `PassSteps` live?
3. Which project types use `PassSteps`?
4. Which Embabel pieces does `PassSteps` use, and where?

### Answers

1. What each stage of a run does.
2. `factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSteps.java`.
3. [FactoryPass](FactoryPass.md), [RunConfig](../../config/RunConfig.md), [ScreenOverride](ScreenOverride.md) and [Stage](Stage.md).
4. Embabel operation context: `OperationContext` in `screen`, `judge`, `design`, `afterVerdict` and 10 more. Embabel prompt runner: `PromptRunner` in `attempt`; `LlmInvocation` in `modelUsed`. Embabel tools: `ToolControlFlowSignal` in `controlsFlow`. Embabel call failures: `ActionException` in `failed`. Embabel blackboard: `Blackboard` in `texts` and `requirements`.
