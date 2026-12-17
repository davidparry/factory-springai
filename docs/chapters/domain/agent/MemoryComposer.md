# MemoryComposer

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryComposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryComposer.java).

## The type

Builds one call's memory pack. Each source offers its candidates in turn: the board, then long-term facts, then any source a module adds. A candidate the `EligibilityPolicy` refuses is left out whatever its rank, and so is one that only repeats the task or what an earlier candidate says, and one from a staged pack block while the `MemoryRollout` does not name the agent. The `ContextPlanner` fits the rest to the model's budget, required memory first, and the manifest names every candidate left out and why. A pack is built before each model's call, so a call that moves to another model gets a pack planned for that model's window. The `ManifestPolicy` decides what the call's attempt keeps of it.

Public surface:

- `MemoryComposer(List<CandidateSource> sources, EligibilityPolicy eligibility, ManifestPolicy manifests, MemoryRollout rollout)`: `sources` are asked in this order, and an earlier source's candidate wins a repeat.
- `MemoryComposer(List<CandidateSource> sources, EligibilityPolicy eligibility, ManifestPolicy manifests)`: A composer whose staged blocks reach no agent's prompt.
- `static MemoryComposer standard(LongTermMemory longTerm, List<CandidateSource> more, ManifestPolicy manifests, MemoryRollout rollout)`: The board, then `longTerm`'s eager facts, then `more`, under the standard eligibility rules, with each attempt keeping what `manifests` keeps of its pack and the agents `rollout` names seeing what their staged blocks offer.
- `MemoryPack compose(MemoryQuery query, ContextRequest frame, ContextPlanner planner)`: The pack for `query`'s call, planned by `planner`, or a `context-budget` `StepFailureException` when the task or the required memory cannot fit.
- `void record(AttemptReport report, MemoryPack pack)`: Puts on `report` what this composer's `ManifestPolicy` keeps of `pack`.
- `void shown(Collection<String> ids)`: Tells every source which candidates, by id, an answered call was shown.

## Training

1. What is `MemoryComposer` responsible for?
2. Which methods does `MemoryComposer` expose?
3. What does the test `theBoardThenFactsCompeteAndTheManifestNamesWhatWasChosen` cover?

### Answers

1. Builds one call's memory pack.
2. `standard`, `compose`, `record`, `shown`.
3. `theBoardThenFactsCompeteAndTheManifestNamesWhatWasChosen` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/MemoryComposerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/MemoryComposerTest.java): The board competes first and facts after it, and the manifest records what the call was given. Other tests in that file: `anEntryThatOnlyRepeatsTheTaskIsLeftOutAndNamed`, `aFactThatRepeatsABoardEntryIsLeftOutAndNamed`, `theBoardKeepsItsRepeatsAndAnyOtherSourceShowsATextOnce`, `anIneligibleCandidateIsLeftOutForItsReasonAndCannotHideALaterRepeat`, `aStagedBlocksMemoriesAreShadowUntilTheRolloutNamesTheAgent`, `whatTheBudgetCannotHoldIsNamedAsLeftOutToFitTheWindow`, `theProfileRevisionAndTheProjectionGenerationReachTheFingerprintAndTheManifest`, `standardAsksTheBoardThenFactsThenTheSourcesAModuleAdds`, `shownTellsEverySourceWhatAnAnsweredCallWasShown`, `anAttemptKeepsWhatTheManifestPolicyKeepsOfItsPack`, `aComposerNeedsItsPoliciesAndAPackItsQueryFrameAndPlanner`, `anOfferIsReadAtASessionGenerationThatIsABoardSequence`.
