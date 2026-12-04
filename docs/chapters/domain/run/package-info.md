# package-info

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/package-info.java).

## The type

A work's run, from intake to completion. A `RunDriver` drives each pass: `RunCoordinator` asks the `RunPolicy` for the next step after every step and runs it within the run's `RunLimits`, keeping the run's status on the board so that calling it again resumes the run, and the graph engine walks the same pass on Spring AI Agent. Before the policy is asked, each pass has the `PromptScreen` check the requirements and every answer a person gave, and a refusal escalates the run. A reviewer can allow that text, and a run escalated for a screen reason is driven again. `KillSwitch` stops the next step, and a start records its owner and risk tier. Its ports are `RunIntake` and `RunNotice` for messages, `RunArchive` for a completed run's board, `SecretSource` for secrets, `ScreenModel` for the model the screen asks about that text, and `RunObserver` for metrics and traces; `RunMemory` draws on memory contexts at the first start and adds to them at completion.

Types in this package:

- [ContextRunMemory](ContextRunMemory.md)
- [HumanDecision](HumanDecision.md)
- [HumanDelivery](HumanDelivery.md)
- [HumanDesk](HumanDesk.md)
- [HumanGate](HumanGate.md)
- [HumanLink](HumanLink.md)
- [HumanLinks](HumanLinks.md)
- [HumanNotice](HumanNotice.md)
- [HumanNotifier](HumanNotifier.md)
- [HumanRequest](HumanRequest.md)
- [HumanRequestStatus](HumanRequestStatus.md)
- [IntakeMessage](IntakeMessage.md)
- [IntakePump](IntakePump.md)
- [KillSwitch](KillSwitch.md)
- [LinkTarget](LinkTarget.md)
- [LongTermRunMemory](LongTermRunMemory.md)
- [NextStep](NextStep.md)
- [PromptScreen](PromptScreen.md)
- [ReadinessThenDesign](ReadinessThenDesign.md)
- [RecordedAttempt](RecordedAttempt.md)
- [RequestTokens](RequestTokens.md)
- [RiskTier](RiskTier.md)
- [RunArchive](RunArchive.md)
- [RunBoard](RunBoard.md)
- [RunCoordinator](RunCoordinator.md)
- [RunDriver](RunDriver.md)
- [RunGovernance](RunGovernance.md)
- [RunIntake](RunIntake.md)
- [RunLimits](RunLimits.md)
- [RunMemory](RunMemory.md)
- [RunNotice](RunNotice.md)
- [RunObserver](RunObserver.md)
- [RunPolicy](RunPolicy.md)
- [RunRequest](RunRequest.md)
- [RunResult](RunResult.md)
- [RunState](RunState.md)
- [RunStatus](RunStatus.md)
- [ScreenDecision](ScreenDecision.md)
- [ScreenListener](ScreenListener.md)
- [ScreenModel](ScreenModel.md)
- [ScreenOverride](ScreenOverride.md)
- [ScreenQuestion](ScreenQuestion.md)
- [SecretSource](SecretSource.md)
- [StatusNotice](StatusNotice.md)
- [UnownedStart](UnownedStart.md)

## Training

1. What is the package `com.davidparry.factory.domain.run` for?
2. Which types does it hold?

### Answers

1. A work's run, from intake to completion.
2. `ContextRunMemory`, `HumanDecision`, `HumanDelivery`, `HumanDesk`, `HumanGate`, `HumanLink`, `HumanLinks`, `HumanNotice`, `HumanNotifier`, `HumanRequest`, `HumanRequestStatus`, `IntakeMessage`, `IntakePump`, `KillSwitch`, `LinkTarget`, `LongTermRunMemory`, `NextStep`, `PromptScreen`, `ReadinessThenDesign`, `RecordedAttempt`, `RequestTokens`, `RiskTier`, `RunArchive`, `RunBoard`, `RunCoordinator`, `RunDriver`, `RunGovernance`, `RunIntake`, `RunLimits`, `RunMemory`, `RunNotice`, `RunObserver`, `RunPolicy`, `RunRequest`, `RunResult`, `RunState`, `RunStatus`, `ScreenDecision`, `ScreenListener`, `ScreenModel`, `ScreenOverride`, `ScreenQuestion`, `SecretSource`, `StatusNotice`, `UnownedStart`.
