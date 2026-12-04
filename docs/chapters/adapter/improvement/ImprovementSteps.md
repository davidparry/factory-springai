# ImprovementSteps

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementSteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementSteps.java).

## The type

Triage, draft and review for one stopped pass: triage names the agent that failed and the kind of change, a publishable change is drafted and reviewed, and a draft the review or the path allowlist rejects is drafted once more with the rejection. Each step's reply is a typed object from its model, asked through `Model`.

Public surface:

- `ImprovementSteps(ImprovementStore store)`
- `Decision judge(ImprovementCase input, Model model, DraftLoop loop)`: What triage, draft and review decide about `input`: `loop` drafts until a draft is accepted or its tries run out, and returns the best.

Nested record `ImprovementSteps.Triage`: Triage's reply: the agent that failed, how it did, and the kind of change that would fix it.

- `Triage(String agent, String verdict, String changeKind, String suggestion)`

Nested record `ImprovementSteps.DraftFile`: One drafted file, written whole.

- `DraftFile(String path, String content)`

Nested record `ImprovementSteps.Draft`: The draft's reply: what the files now say and why, and the files.

- `Draft(String suggestion, List<DraftFile> files)`

Nested record `ImprovementSteps.Review`: The review's reply: whether the draft fixes the failure, and why.

- `Review(Boolean accepted, String suggestion)`

Nested record `ImprovementSteps.Checked`: A draft's check: whether the review accepted it and every path is allowed, the review's suggestion, and the rejection the next draft answers.

- `Checked(boolean accepted, String suggestion, String rejection)`
- `double getScore()`

Nested interface `ImprovementSteps.DraftLoop`: Drafts until a check accepts a draft or the tries run out, then returns the best draft.

- `Draft run(Function<String, Draft> draft, Function<Draft, Checked> check)`
- `static DraftLoop upTo(int tries)`: At most `tries` drafts, in this thread, keeping the first accepted or else the first.

Nested interface `ImprovementSteps.Model`: One typed reply from an improvement agent's model, given its template's message.

- `<T> T ask(AgentId agent, Class<T> type, String message)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ImprovementSteps uses `Logger` in this file.
- **Embabel RepeatUntilAcceptable.** A loop that drafts, evaluates the draft, and drafts again with the evaluation's feedback until a draft scores at the threshold or the loop runs out of iterations; AttemptHistory holds the drafts so far. ImprovementAgent drafts and reviews one change in it as a sub-process: two drafts at most, at a threshold of 1.0, a review's rejection going into the next draft as its Feedback. In `ImprovementSteps`: `Feedback`, which `Checked` implements.

## Training

1. What is `ImprovementSteps` responsible for?
2. Which methods does `ImprovementSteps` expose?
3. What does the test `aTriageThatNamesNoFactoryAgentKeepsTheJudgmentOnTheFallback` cover?
4. Which Embabel pieces does `ImprovementSteps` use, and where?

### Answers

1. Triage, draft and review for one stopped pass: triage names the agent that failed and the kind of change, a publishable change is drafted and reviewed, and a draft the review or the path allowlist rejects is drafted once more with the rejection.
2. `judge`.
3. `aTriageThatNamesNoFactoryAgentKeepsTheJudgmentOnTheFallback` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementStepsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementStepsTest.java) is the first test of `ImprovementSteps`. It exercises the behavior named by that method: a triage that names no factory agent keeps the judgment on the fallback. Other tests in that file: `aVerdictAndAChangeKindTriageCannotSpellAreMissedAndAnInstruction`, `aDraftThatFailsKeepsTheJudgmentAsAnInstruction`, `aConfigurationDraftWithNoFilesIsRedraftedWithTheAgentsEarlierJudgments`, `aDraftNoReviewCheckedIsAnInstructionWithTheDraftsSuggestionOrElseTriages`, `onlyAPublishableChangeHasPathsToMatch`.
4. Embabel RepeatUntilAcceptable: `Feedback`, which `Checked` implements.
