# package-info

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/package-info.java).

## The type

A finished pass's replay and the judgment the improvement workflow makes of it. The factory run does not wait for that judgment: it records the conversation and leaves the pass pending for a worker outside the workflow. A `Finding` is one thing with room for improvement in the framework or an application; `FindingStore` keeps them on a board of their own, and `FindingCandidates` offers the open ones to later prompts.

Types in this package:

- [ChangeKind](ChangeKind.md)
- [FileEdit](FileEdit.md)
- [Finding](Finding.md)
- [FindingCandidates](FindingCandidates.md)
- [FindingStore](FindingStore.md)
- [ImprovementStore](ImprovementStore.md)
- [ImprovementWorkflow](ImprovementWorkflow.md)
- [Judgment](Judgment.md)
- [LeasedPass](LeasedPass.md)
- [PassView](PassView.md)
- [PublishResult](PublishResult.md)
- [ReplayTurn](ReplayTurn.md)
- [TurnDraft](TurnDraft.md)
- [TurnKind](TurnKind.md)
- [Verdict](Verdict.md)

## Training

1. What is the package `com.davidparry.factory.domain.improvement` for?
2. Which types does it hold?

### Answers

1. A finished pass's replay and the judgment the improvement workflow makes of it.
2. `ChangeKind`, `FileEdit`, `Finding`, `FindingCandidates`, `FindingStore`, `ImprovementStore`, `ImprovementWorkflow`, `Judgment`, `LeasedPass`, `PassView`, `PublishResult`, `ReplayTurn`, `TurnDraft`, `TurnKind`, `Verdict`.
