# ScreenOverride

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/ScreenOverride.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/ScreenOverride.java).

## The type

Lets a named reviewer overrule the texts on one work that the `InputScreen` still refuses, then runs one pass. The allowance lives in this process, as the screen's verdict cache does. A run escalated by the screen starts over from its blackboard when those texts are allowed. Any other final status stays as it was recorded. Rewriting or deleting a memory context is what stops a stored answer from reaching a later run.

Public surface:

- `ScreenOverride(AgentPlatform platform, InputScreen screen, Supplier<DecisionService> decider, Runs runs)`: `decider` gives the decision service the screen asks outside a run's actions.
- `RunResult allow(WorkId work, String reviewer)`: Allows every requirements text, answer and decision note on `work` that the screen still refuses, then runs one pass.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `ScreenOverride`: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `allow`.
- **Embabel decisions.** Multiple-choice questions about a text, asked of the DecisionService the registry holds for a role. ScreenQuestions is the input screen's DecisionSpec of three ChoiceQuestionSpecs, and InputScreen asks it of the screen role's service and reads each answer's probabilities. PhraseDecisions and ModelJarsDecisions are the factory's own services, which answer a whole set as one QuestionSetExecution. In `ScreenOverride`: `DecisionService` in `decider` and the constructor.

## Training

1. What is `ScreenOverride` responsible for?
2. Which methods does `ScreenOverride` expose?
3. Which project types use `ScreenOverride`?
4. Which Embabel pieces does `ScreenOverride` use, and where?

### Answers

1. Lets a named reviewer overrule the texts on one work that the `InputScreen` still refuses, then runs one pass.
2. `allow`.
3. [RunConfig](../../config/RunConfig.md) and [ScreenOverrideController](../../admin/ScreenOverrideController.md).
4. Embabel platform and processes: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `allow`. Embabel decisions: `DecisionService` in `decider` and the constructor.
