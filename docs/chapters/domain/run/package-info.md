# package-info

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/package-info.java).

## The type

A work's run, from intake to completion. A `RunDriver` drives each pass: readiness, with clarification rounds until the requirements are ready, then design and traceability, within the run's `RunLimits`, keeping the run's status on the board so that calling it again resumes the run. When a pass starts, the `PromptScreen` checks the requirements and every answer a person gave, and a refusal escalates the run. A reviewer can allow that text, and a run escalated for a screen reason is driven again. `KillSwitch` stops the next step, and a start records its owner and risk tier. `LeasedRunDriver` lets one pass of a work run at a time, holding the work's turn in `PassLocks`. Its ports are `RunIntake` and `RunNotice` for messages, `RunArchive` for a completed run's board, `SecretSource` for secrets, `ScreenModel` for the model the screen asks about that text, and `RunObserver` for metrics and traces; `RunMemory` draws on memory contexts at the first start and adds to them at completion.

Types in this package:

- [ApplicationLocator](ApplicationLocator.md)
- [ApprovalResumeJobs](ApprovalResumeJobs.md)
- [BoardMemoryJobs](BoardMemoryJobs.md)
- [ContextRunMemory](ContextRunMemory.md)
- [CopyPolicy](CopyPolicy.md)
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
- [IntakeInbox](IntakeInbox.md)
- [IntakeMessage](IntakeMessage.md)
- [IntakePump](IntakePump.md)
- [KillSwitch](KillSwitch.md)
- [LeasedRunDriver](LeasedRunDriver.md)
- [LinkTarget](LinkTarget.md)
- [LongTermRunMemory](LongTermRunMemory.md)
- [MemoryJob](MemoryJob.md)
- [MemoryJobDone](MemoryJobDone.md)
- [MemoryJobs](MemoryJobs.md)
- [PassLocks](PassLocks.md)
- [PromptScreen](PromptScreen.md)
- [PublicationPolicy](PublicationPolicy.md)
- [RecordedAttempt](RecordedAttempt.md)
- [RequestTokens](RequestTokens.md)
- [RiskTier](RiskTier.md)
- [RunArchive](RunArchive.md)
- [RunBoard](RunBoard.md)
- [RunDriver](RunDriver.md)
- [RunGovernance](RunGovernance.md)
- [RunIntake](RunIntake.md)
- [RunLimits](RunLimits.md)
- [RunMemory](RunMemory.md)
- [RunNotice](RunNotice.md)
- [RunObserver](RunObserver.md)
- [RunRequest](RunRequest.md)
- [RunResult](RunResult.md)
- [RunState](RunState.md)
- [RunStatus](RunStatus.md)
- [ScreenAllowance](ScreenAllowance.md)
- [ScreenDecision](ScreenDecision.md)
- [ScreenListener](ScreenListener.md)
- [ScreenModel](ScreenModel.md)
- [ScreenOverride](ScreenOverride.md)
- [ScreenQuestion](ScreenQuestion.md)
- [SecretSource](SecretSource.md)
- [SeenDeliveries](SeenDeliveries.md)
- [SessionIndex](SessionIndex.md)
- [StatusNotice](StatusNotice.md)
- [UnownedStart](UnownedStart.md)

## Training

1. What is the package `com.davidparry.factory.domain.run` for?
2. Which types does it hold?

### Answers

1. A work's run, from intake to completion.
2. `ApplicationLocator`, `ApprovalResumeJobs`, `BoardMemoryJobs`, `ContextRunMemory`, `CopyPolicy`, `HumanDecision`, `HumanDelivery`, `HumanDesk`, `HumanGate`, `HumanLink`, `HumanLinks`, `HumanNotice`, `HumanNotifier`, `HumanRequest`, `HumanRequestStatus`, `IntakeInbox`, `IntakeMessage`, `IntakePump`, `KillSwitch`, `LeasedRunDriver`, `LinkTarget`, `LongTermRunMemory`, `MemoryJob`, `MemoryJobDone`, `MemoryJobs`, `PassLocks`, `PromptScreen`, `PublicationPolicy`, `RecordedAttempt`, `RequestTokens`, `RiskTier`, `RunArchive`, `RunBoard`, `RunDriver`, `RunGovernance`, `RunIntake`, `RunLimits`, `RunMemory`, `RunNotice`, `RunObserver`, `RunRequest`, `RunResult`, `RunState`, `RunStatus`, `ScreenAllowance`, `ScreenDecision`, `ScreenListener`, `ScreenModel`, `ScreenOverride`, `ScreenQuestion`, `SecretSource`, `SeenDeliveries`, `SessionIndex`, `StatusNotice`, `UnownedStart`.
