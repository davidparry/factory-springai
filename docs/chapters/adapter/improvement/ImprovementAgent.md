# ImprovementAgent

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementAgent.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementAgent.java).

## The type

The improvement loop, as one Embabel agent: it triages a stopped pass, then drafts and reviews one allowlisted change in an Embabel `RepeatUntilAcceptable` loop of at most two drafts. Each step runs on its pack's role, with its `prompts/<id>.jinja` template and a typed reply. It is not a factory run, so the replay does not record it.

Annotations: `@Agent(name = ImprovementAgent.NAME, description = "Triage a stopped factory pass, then draft and review one change")`.

Public surface:

- `String NAME = "factory-improvement"`
- `Decision judge(ImprovementCase input, ActionContext context, ImprovementSteps steps, AgentPacks packs)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel agents and actions.** An @Agent class holds @Action methods, and Embabel's goal-oriented planner chains them by their types: an action can run once the blackboard holds an object of each type it takes, what it returns goes onto the blackboard, and the planner plans again after every action. A @State type is a state machine whose states carry actions of their own; when one returns the next state, Embabel hides the state it leaves. @AchievesGoal marks an action that ends the process at a goal, and @Provided a parameter the platform supplies rather than the blackboard. FactoryPass is the factory's pass, Stage's records are its states from screening to its four goals, and ImprovementAgent is a second agent, which judges a stopped pass. In `ImprovementAgent`: `@AchievesGoal` and `@Action` on `judge`; `@Agent` on `ImprovementAgent`; `@Provided` in `judge`.
- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `ImprovementAgent`: `ActionContext` in `judge`.
- **Embabel RepeatUntilAcceptable.** A loop that drafts, evaluates the draft, and drafts again with the evaluation's feedback until a draft scores at the threshold or the loop runs out of iterations; AttemptHistory holds the drafts so far. ImprovementAgent drafts and reviews one change in it as a sub-process: two drafts at most, at a threshold of 1.0, a review's rejection going into the next draft as its Feedback. In `ImprovementAgent`: `AttemptHistory` and `RepeatUntilAcceptableBuilder` in `judge`.

## Training

1. What is `ImprovementAgent` responsible for?
2. Which methods does `ImprovementAgent` expose?
3. What does the test `anAcceptedDraftBecomesThePacksChange` cover?
4. Which Embabel pieces does `ImprovementAgent` use, and where?

### Answers

1. The improvement loop, as one Embabel agent: it triages a stopped pass, then drafts and reviews one allowlisted change in an Embabel `RepeatUntilAcceptable` loop of at most two drafts.
2. `judge`.
3. `anAcceptedDraftBecomesThePacksChange` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementAgentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementAgentTest.java) is the first test of `ImprovementAgent`. It exercises the behavior named by that method: an accepted draft becomes the packs change. Other tests in that file: `aDraftOutsideTheAllowlistIsDraftedOnceMoreWithItsRejection`, `draftsTheReviewNeverAcceptsLeaveAnInstructionThatIsNotPublished`, `aTriageThatFailsKeepsAJudgmentOnThePassesFirstAgent`.
4. Embabel agents and actions: `@AchievesGoal` and `@Action` on `judge`; `@Agent` on `ImprovementAgent`; `@Provided` in `judge`. Embabel operation context: `ActionContext` in `judge`. Embabel RepeatUntilAcceptable: `AttemptHistory` and `RepeatUntilAcceptableBuilder` in `judge`.
